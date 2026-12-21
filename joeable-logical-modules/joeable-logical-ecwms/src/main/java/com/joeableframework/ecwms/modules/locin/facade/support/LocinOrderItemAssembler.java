package com.joeableframework.ecwms.modules.locin.facade.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.catalog.SkuCatalog;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.ExtFieldConfig;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.locin.convert.LocinOrderConvert;
import com.joeableframework.ecwms.modules.locin.convert.LocinOrderItemConvert;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderItemParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinOrderDetail;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrder;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrderItem;
import com.joeableframework.ecwms.modules.locin.service.ILocinOrderItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** 入库订单的商品快照、扩展属性、明细进度与按单位合计。 */
@Component
@RequiredArgsConstructor
public class LocinOrderItemAssembler {

    private final AuditNameResolver auditNameResolver;
    private final ICustomerService customerService;
    private final IWarehouseService warehouseService;
    private final ILocinOrderItemService locinOrderItemService;
    private final LocinOrderConvert locinOrderConvert;
    private final LocinOrderItemConvert locinOrderItemConvert;
    private final SkuCatalog skuCatalog;
    private final LocinExtFields locinExtFields;
    private final LocinOrderProgress locinOrderProgress;

    public List<LocinOrderDetail> rows(List<LocinOrder> headers, boolean detail, boolean edit) {
        if (headers.isEmpty()) {
            return List.of();
        }
        var ids = headers.stream().map(LocinOrder::getLocinOrderId).toList();
        var lines = locinOrderItemService.listByOrderIds(ids);
        var grouped = lines.stream().collect(Collectors.groupingBy(LocinOrderItem::getLocinOrderId));
        var customerIds = Stream.concat(headers.stream().flatMap(h -> Stream.of(h.getEntrusterId(), h.getSupplierId())),
                        lines.stream().map(LocinOrderItem::getShipperId)).filter(Objects::nonNull).distinct().toList();
        var customers = customerService.listIdentitiesByIds(customerIds).stream()
                .collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
        var warehouseIds = headers.stream().map(LocinOrder::getWarehouseId).distinct().toList();
        var warehouses = warehouseService.listByIds(warehouseIds).stream()
                .collect(Collectors.toMap(Warehouse::getWarehouseId, Warehouse::getWarehouseName));
        var active = locinOrderProgress.activeTasks(lines.stream().map(LocinOrderItem::getLocinOrderItemId).toList());
        var rows = headers.stream().map(header -> {
            var data = locinOrderConvert.toDetail(header);
            data.setWarehouseName(warehouses.get(header.getWarehouseId()));
            data.setEntrusterName(customers.get(header.getEntrusterId()));
            data.setSupplierName(customers.get(header.getSupplierId()));
            var items = grouped.getOrDefault(header.getLocinOrderId(), List.of());
            if (detail) {
                data.setLocinExtJson(locinExtFields.basic(header.getEntrusterId(), header.getLocinExtJson(), edit));
            }
            List<ExtFieldConfig> configs = detail ? locinExtFields.items(header.getEntrusterId()) : List.of();
            var itemRows = items.stream().map(item -> {
                var row = locinOrderItemConvert.toRow(item);
                if (detail) {
                    row.setShipperName(customers.get(item.getShipperId()));
                    row.setPackSnapshot(skuCatalog.readPack(item.getPackSnapshot()));
                    row.setPackName(row.getPackSnapshot().getPackName());
                    row.setItemExtJson(locinExtFields.read(item.getItemExtJson(), configs, edit));
                }
                var tasks = active.getOrDefault(item.getLocinOrderItemId(), List.of());
                row.setAvailableQty(LocinOrderProgress.available(item, tasks));
                row.setActQty(LocinTotalsCalculator.sum(tasks, LocinJobTaskItem::getActQty));
                row.setPutQty(LocinTotalsCalculator.sum(tasks, LocinJobTaskItem::getPutQty));
                return row;
            }).toList();
            if (detail) {
                data.setItems(itemRows);
            }
            data.setTotals(LocinTotalsCalculator.order(itemRows));
            return data;
        }).toList();
        auditNameResolver.fillAudit(rows);
        return rows;
    }

    public List<LocinOrderItem> prepare(LocinOrder header, List<LocinOrderItemParam> params) {
        String id = header.getLocinOrderId();
        var previous = id == null ? new java.util.HashMap<String, LocinOrderItem>()
                : locinOrderItemService.listByOrderIds(List.of(id)).stream().collect(Collectors.toMap(LocinOrderItem::getLocinOrderItemId, Function.identity()));
        var configs = locinExtFields.items(header.getEntrusterId());
        var items = new ArrayList<LocinOrderItem>();
        for (var input : params) {
            var item = locinOrderItemConvert.toEntity(input);
            var original = previous.remove(input.getLocinOrderItemId());
            if (input.getLocinOrderItemId() != null && original == null) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "明细重复或不属于当前单据");
            }
            item.setEntrusterId(header.getEntrusterId());
            item.setLineNo(items.size() + 1);
            item.setSysOrgCode(header.getSysOrgCode());
            item.setTaskPiece(BigDecimal.ZERO);
            item.setTaskQty(BigDecimal.ZERO);
            item.setTaskVolume(BigDecimal.ZERO);
            item.setTaskNetWeight(BigDecimal.ZERO);
            item.setTaskGrossWeight(BigDecimal.ZERO);
            validate(item, false);
            locinExtFields.merge(original == null ? null : original.getItemExtJson(), input.getItemExtJson(), configs,
                    item::setItemExtJson);
            items.add(item);
        }
        return items;
    }

    public void validate(LocinOrderItem item, boolean audit) {
        var snapshot = skuCatalog.snapshot(item.getEntrusterId(), item.getShipperId(), item.getSupplierId(),
                item.getSkuId(), item.getPackId(), item.getPieceUnit(), item.getOrderPiece(),
                item.getOrderQty(), item.getBarcode());
        var sku = snapshot.getSku();
        if (audit && (!Objects.equals(item.getQtyUnit(), sku.getQtyUnit())
                || !Objects.equals(item.getVolumeUnit(), sku.getVolumeUnit())
                || !Objects.equals(item.getWeightUnit(), sku.getWeightUnit()))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "商品单位已变化，请重新保存单据");
        }
        var amount = skuCatalog.validateMeasures(sku, item.getCountryCode(), item.getProductionDate(),
                item.getExpiryDate(), item.getOrderNetWeight(), item.getOrderGrossWeight(), item.getOrderVolume(),
                item.getOrderQty(), item.getPrice(), item.getCurrencyCode());
        if (!audit) {
            locinOrderItemConvert.snapshot(sku, item);
            item.setPackSnapshot(snapshot.getPack());
            item.setTotalAmount(amount);
            if (item.getCountryCode() == null) {
                item.setCountryCode(sku.getCountryCode());
            }
        }
    }
}
