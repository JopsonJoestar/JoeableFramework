package com.joeableframework.ecwms.modules.locin.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.ExtFieldConfig;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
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
import com.joeableframework.ecwms.modules.locin.service.OrderProgress;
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
class LocinOrderLines {

    private final BaseAccess access;
    private final ICustomerService customerService;
    private final IWarehouseService warehouseService;
    private final ILocinOrderItemService locinOrderItemService;
    private final LocinOrderConvert locinOrderConvert;
    private final LocinOrderItemConvert locinOrderItemConvert;
    private final InboundCatalog catalog;
    private final InboundAttributes attributes;
    private final OrderProgress progress;

    List<LocinOrderItem> list(String id) {
        return locinOrderItemService.list(Wrappers.<LocinOrderItem>lambdaQuery().eq(LocinOrderItem::getLocinOrderId, id)
                .orderByAsc(LocinOrderItem::getLineNo));
    }

    List<LocinOrderDetail> rows(List<LocinOrder> headers, boolean detail, boolean edit) {
        if (headers.isEmpty()) {
            return List.of();
        }
        var ids = headers.stream().map(LocinOrder::getLocinOrderId).toList();
        var lines = locinOrderItemService.list(Wrappers.<LocinOrderItem>lambdaQuery()
                .in(LocinOrderItem::getLocinOrderId, ids).orderByAsc(LocinOrderItem::getLineNo));
        var grouped = lines.stream().collect(Collectors.groupingBy(LocinOrderItem::getLocinOrderId));
        var customerIds = Stream.concat(headers.stream().flatMap(h -> Stream.of(h.getEntrusterId(), h.getSupplierId())),
                        lines.stream().map(LocinOrderItem::getShipperId)).filter(Objects::nonNull).distinct().toList();
        var customers = customerService.listIdentitiesByIds(customerIds).stream()
                .collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
        var warehouseIds = headers.stream().map(LocinOrder::getWarehouseId).distinct().toList();
        var warehouses = warehouseService.listByIds(warehouseIds).stream()
                .collect(Collectors.toMap(Warehouse::getWarehouseId, Warehouse::getWarehouseName));
        var active = progress.activeTasks(lines.stream().map(LocinOrderItem::getLocinOrderItemId).toList());
        var rows = headers.stream().map(header -> {
            var data = locinOrderConvert.toDetail(header);
            data.setWarehouseName(warehouses.get(header.getWarehouseId()));
            data.setEntrusterName(customers.get(header.getEntrusterId()));
            data.setSupplierName(customers.get(header.getSupplierId()));
            var items = grouped.getOrDefault(header.getLocinOrderId(), List.of());
            if (detail) {
                data.setLocinExtJson(attributes.basic(header.getEntrusterId(), header.getLocinExtJson(), edit));
            }
            List<ExtFieldConfig> configs = detail ? attributes.items(header.getEntrusterId()) : List.of();
            var itemRows = items.stream().map(item -> {
                var row = locinOrderItemConvert.toRow(item);
                if (detail) {
                    row.setShipperName(customers.get(item.getShipperId()));
                    row.setPackSnapshot(catalog.readPack(item.getPackSnapshot()));
                    row.setPackName(row.getPackSnapshot().getPackName());
                    row.setItemExtJson(attributes.read(item.getItemExtJson(), configs, edit));
                }
                var tasks = active.getOrDefault(item.getLocinOrderItemId(), List.of());
                row.setAvailableQty(OrderProgress.available(item, tasks));
                row.setActQty(OrderProgress.sum(tasks, LocinJobTaskItem::getActQty));
                row.setPutQty(OrderProgress.sum(tasks, LocinJobTaskItem::getPutQty));
                return row;
            }).toList();
            if (detail) {
                data.setItems(itemRows);
            }
            data.setTotals(InboundTotals.order(itemRows));
            return data;
        }).toList();
        access.fillAudit(rows);
        return rows;
    }

    List<LocinOrderItem> prepare(LocinOrder header, List<LocinOrderItemParam> params) {
        String id = header.getLocinOrderId();
        var previous = id == null ? new java.util.HashMap<String, LocinOrderItem>()
                : list(id).stream().collect(Collectors.toMap(LocinOrderItem::getLocinOrderItemId, Function.identity()));
        var configs = attributes.items(header.getEntrusterId());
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
            attributes.merge(original == null ? null : original.getItemExtJson(), input.getItemExtJson(), configs,
                    item::setItemExtJson);
            items.add(item);
        }
        return items;
    }

    void validate(LocinOrderItem item, boolean audit) {
        var snapshot = catalog.snapshot(item.getEntrusterId(), item.getShipperId(), item.getSupplierId(),
                item.getSkuId(), item.getPackId(), item.getPieceUnit(), item.getOrderPiece(),
                item.getOrderQty(), item.getBarcode());
        var sku = snapshot.getSku();
        if (audit && (!Objects.equals(item.getQtyUnit(), sku.getQtyUnit())
                || !Objects.equals(item.getVolumeUnit(), sku.getVolumeUnit())
                || !Objects.equals(item.getWeightUnit(), sku.getWeightUnit()))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "商品单位已变化，请重新保存单据");
        }
        var amount = catalog.validateMeasures(sku, item.getCountryCode(), item.getProductionDate(),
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

    void replace(String id, List<LocinOrderItem> items, boolean edit) {
        if (edit) {
            remove(id);
        }
        items.forEach(item -> item.setLocinOrderId(id));
        InboundChecks.saved(locinOrderItemService.saveBatch(items));
    }

    void remove(String id) {
        InboundChecks.updated(locinOrderItemService.delete(Wrappers.<LocinOrderItem>lambdaQuery().eq(LocinOrderItem::getLocinOrderId, id)));
    }
}
