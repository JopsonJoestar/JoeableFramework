package com.joeableframework.ecwms.modules.locout.facade.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.modules.basedata.catalog.SkuCatalog;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.ExtFieldConfig;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.locout.convert.LocoutJobConvert;
import com.joeableframework.ecwms.modules.locout.convert.LocoutJobTaskItemConvert;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobTaskItemParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutJobDetail;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobTaskItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** 出库作业的商品快照、扩展属性、明细进度与按单位合计。 */
@Component
@RequiredArgsConstructor
public class LocoutJobTaskAssembler {

    private final AuditNameResolver auditNameResolver;
    private final ICustomerService customerService;
    private final IWarehouseService warehouseService;
    private final ILocoutJobTaskItemService locoutJobTaskItemService;
    private final LocoutJobConvert locoutJobConvert;
    private final LocoutJobTaskItemConvert locoutJobTaskItemConvert;
    private final SkuCatalog skuCatalog;
    private final LocoutExtFields locoutExtFields;

    public List<LocoutJobDetail> rows(List<LocoutJob> headers, boolean detail, boolean edit) {
        if (headers.isEmpty()) {
            return List.of();
        }
        var ids = headers.stream().map(LocoutJob::getLocoutJobId).toList();
        var lines = locoutJobTaskItemService.listByJobIds(ids);
        var grouped = lines.stream().collect(Collectors.groupingBy(LocoutJobTaskItem::getLocoutJobId));
        var customerIds = Stream.concat(headers.stream().flatMap(h -> Stream.of(h.getEntrusterId(), h.getCarrierId())),
                        lines.stream().map(LocoutJobTaskItem::getShipperId)).filter(Objects::nonNull).distinct().toList();
        var customers = customerService.listIdentitiesByIds(customerIds).stream()
                .collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
        var warehouseIds = headers.stream().map(LocoutJob::getWarehouseId).distinct().toList();
        var warehouses = warehouseService.listByIds(warehouseIds).stream()
                .collect(Collectors.toMap(Warehouse::getWarehouseId, Warehouse::getWarehouseName));
        var rows = headers.stream().map(header -> {
            var data = locoutJobConvert.toDetail(header);
            data.setWarehouseName(warehouses.get(header.getWarehouseId()));
            data.setEntrusterName(customers.get(header.getEntrusterId()));
            data.setCarrierName(customers.get(header.getCarrierId()));
            var items = grouped.getOrDefault(header.getLocoutJobId(), List.of());
            if (detail) {
                data.setLocoutExtJson(locoutExtFields.basic(header.getEntrusterId(), header.getLocoutExtJson(), edit));
            }
            List<ExtFieldConfig> configs = detail ? locoutExtFields.items(header.getEntrusterId()) : List.of();
            var itemRows = items.stream().map(item -> {
                var row = locoutJobTaskItemConvert.toRow(item);
                row.setWarehouseId(header.getWarehouseId());
                row.setLocoutJobNo(header.getLocoutJobNo());
                row.setLocoutJobWaveId(header.getLocoutJobWaveId());
                if (detail) {
                    row.setShipperName(customers.get(item.getShipperId()));
                    row.setPackSnapshot(skuCatalog.readPack(item.getPackSnapshot()));
                    row.setPackName(row.getPackSnapshot().getPackName());
                    row.setItemExtJson(locoutExtFields.read(item.getItemExtJson(), configs, edit));
                }
                return row;
            }).toList();
            if (detail) {
                data.setItems(itemRows);
            }
            data.setTaskCount(items.size());
            data.setPlannedCount((int) items.stream().filter(task -> task.getPlanQty().compareTo(task.getTaskQty()) == 0).count());
            data.setPickedCount((int) items.stream().filter(task -> task.getPickQty().compareTo(task.getTaskQty()) == 0).count());
            data.setTotals(LocoutTotalsCalculator.job(items));
            return data;
        }).toList();
        auditNameResolver.fillAudit(rows);
        return rows;
    }

    public List<LocoutJobTaskItem> prepare(LocoutJob header, List<LocoutJobTaskItemParam> params) {
        String id = header.getLocoutJobId();
        var previous = id == null ? new java.util.HashMap<String, LocoutJobTaskItem>()
                : locoutJobTaskItemService.listByJobIds(List.of(id)).stream().collect(Collectors.toMap(LocoutJobTaskItem::getLocoutJobTaskItemId, Function.identity()));
        var configs = locoutExtFields.items(header.getEntrusterId());
        var items = new ArrayList<LocoutJobTaskItem>();
        for (var input : params) {
            var item = locoutJobTaskItemConvert.toEntity(input);
            var original = previous.remove(input.getLocoutJobTaskItemId());
            if (input.getLocoutJobTaskItemId() != null && original == null) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "明细重复或不属于当前单据");
            }
            item.setEntrusterId(header.getEntrusterId());
            item.setLineNo(items.size() + 1);
            item.setSysOrgCode(header.getSysOrgCode());
            item.setLocoutStatus(LocoutStatusEnum.DRAFT);
            item.setPlanPiece(BigDecimal.ZERO);
            item.setPlanQty(BigDecimal.ZERO);
            item.setPlanVolume(BigDecimal.ZERO);
            item.setPlanNetWeight(BigDecimal.ZERO);
            item.setPlanGrossWeight(BigDecimal.ZERO);
            item.setPickPiece(BigDecimal.ZERO);
            item.setPickQty(BigDecimal.ZERO);
            item.setPickVolume(BigDecimal.ZERO);
            item.setPickNetWeight(BigDecimal.ZERO);
            item.setPickGrossWeight(BigDecimal.ZERO);
            item.setReviewPiece(BigDecimal.ZERO);
            item.setReviewQty(BigDecimal.ZERO);
            item.setReviewVolume(BigDecimal.ZERO);
            item.setReviewNetWeight(BigDecimal.ZERO);
            item.setReviewGrossWeight(BigDecimal.ZERO);
            item.setLoadPiece(BigDecimal.ZERO);
            item.setLoadQty(BigDecimal.ZERO);
            item.setLoadVolume(BigDecimal.ZERO);
            item.setLoadNetWeight(BigDecimal.ZERO);
            item.setLoadGrossWeight(BigDecimal.ZERO);
            validate(item, false);
            locoutExtFields.merge(original == null ? null : original.getItemExtJson(), input.getItemExtJson(), configs,
                    item::setItemExtJson);
            items.add(item);
        }
        return items;
    }

    public void validate(LocoutJobTaskItem item, boolean audit) {
        if (item.getQcStatus() == QcStatusEnum.DEFECTIVE) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "仅允许合格品出库");
        }
        item.setQcStatus(QcStatusEnum.NORMAL);
        var snapshot = skuCatalog.snapshot(item.getEntrusterId(), item.getShipperId(), item.getSupplierId(),
                item.getSkuId(), item.getPackId(), item.getPieceUnit(), item.getTaskPiece(),
                item.getTaskQty(), item.getBarcode());
        var sku = snapshot.getSku();
        if (audit && (!Objects.equals(item.getQtyUnit(), sku.getQtyUnit())
                || !Objects.equals(item.getVolumeUnit(), sku.getVolumeUnit())
                || !Objects.equals(item.getWeightUnit(), sku.getWeightUnit()))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "商品单位已变化，请重新保存单据");
        }
        var amount = skuCatalog.validateMeasures(sku, item.getCountryCode(), item.getProductionDate(),
                item.getExpiryDate(), item.getTaskNetWeight(), item.getTaskGrossWeight(), item.getTaskVolume(),
                item.getTaskQty(), item.getPrice(), item.getCurrencyCode());
        if (!audit) {
            locoutJobTaskItemConvert.snapshot(sku, item);
            item.setPackSnapshot(snapshot.getPack());
            item.setTotalAmount(amount);
        }
    }
}
