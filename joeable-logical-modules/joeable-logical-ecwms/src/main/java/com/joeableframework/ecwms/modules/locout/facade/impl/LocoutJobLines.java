package com.joeableframework.ecwms.modules.locout.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.ExtFieldConfig;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.locin.facade.impl.InboundCatalog;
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
class LocoutJobLines {

    private final BaseAccess access;
    private final ICustomerService customerService;
    private final IWarehouseService warehouseService;
    private final ILocoutJobTaskItemService locoutJobTaskItemService;
    private final LocoutJobConvert locoutJobConvert;
    private final LocoutJobTaskItemConvert locoutJobTaskItemConvert;
    private final InboundCatalog catalog;
    private final OutboundAttributes attributes;

    List<LocoutJobTaskItem> list(String id) {
        return locoutJobTaskItemService.list(Wrappers.<LocoutJobTaskItem>lambdaQuery().eq(LocoutJobTaskItem::getLocoutJobId, id)
                .orderByAsc(LocoutJobTaskItem::getLineNo));
    }

    List<LocoutJobDetail> rows(List<LocoutJob> headers, boolean detail, boolean edit) {
        if (headers.isEmpty()) {
            return List.of();
        }
        var ids = headers.stream().map(LocoutJob::getLocoutJobId).toList();
        var lines = locoutJobTaskItemService.list(Wrappers.<LocoutJobTaskItem>lambdaQuery()
                .in(LocoutJobTaskItem::getLocoutJobId, ids).orderByAsc(LocoutJobTaskItem::getLineNo));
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
                data.setLocoutExtJson(attributes.basic(header.getEntrusterId(), header.getLocoutExtJson(), edit));
            }
            List<ExtFieldConfig> configs = detail ? attributes.items(header.getEntrusterId()) : List.of();
            var itemRows = items.stream().map(item -> {
                var row = locoutJobTaskItemConvert.toRow(item);
                row.setWarehouseId(header.getWarehouseId());
                row.setLocoutJobNo(header.getLocoutJobNo());
                row.setLocoutJobWaveId(header.getLocoutJobWaveId());
                if (detail) {
                    row.setShipperName(customers.get(item.getShipperId()));
                    row.setPackSnapshot(catalog.readPack(item.getPackSnapshot()));
                    row.setPackName(row.getPackSnapshot().getPackName());
                    row.setItemExtJson(attributes.read(item.getItemExtJson(), configs, edit));
                }
                return row;
            }).toList();
            if (detail) {
                data.setItems(itemRows);
            }
            data.setTaskCount(items.size());
            data.setPlannedCount((int) items.stream().filter(task -> task.getPlanQty().compareTo(task.getTaskQty()) == 0).count());
            data.setPickedCount((int) items.stream().filter(task -> task.getPickQty().compareTo(task.getTaskQty()) == 0).count());
            data.setTotals(OutboundTotals.job(items));
            return data;
        }).toList();
        access.fillAudit(rows);
        return rows;
    }

    List<LocoutJobTaskItem> prepare(LocoutJob header, List<LocoutJobTaskItemParam> params) {
        String id = header.getLocoutJobId();
        var previous = id == null ? new java.util.HashMap<String, LocoutJobTaskItem>()
                : list(id).stream().collect(Collectors.toMap(LocoutJobTaskItem::getLocoutJobTaskItemId, Function.identity()));
        var configs = attributes.items(header.getEntrusterId());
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
            attributes.merge(original == null ? null : original.getItemExtJson(), input.getItemExtJson(), configs,
                    item::setItemExtJson);
            items.add(item);
        }
        return items;
    }

    void validate(LocoutJobTaskItem item, boolean audit) {
        if (item.getQcStatus() == QcStatusEnum.DEFECTIVE) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "仅允许合格品出库");
        }
        item.setQcStatus(QcStatusEnum.NORMAL);
        var snapshot = catalog.snapshot(item.getEntrusterId(), item.getShipperId(), item.getSupplierId(),
                item.getSkuId(), item.getPackId(), item.getPieceUnit(), item.getTaskPiece(),
                item.getTaskQty(), item.getBarcode());
        var sku = snapshot.getSku();
        if (audit && (!Objects.equals(item.getQtyUnit(), sku.getQtyUnit())
                || !Objects.equals(item.getVolumeUnit(), sku.getVolumeUnit())
                || !Objects.equals(item.getWeightUnit(), sku.getWeightUnit()))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "商品单位已变化，请重新保存单据");
        }
        var amount = catalog.validateMeasures(sku, item.getCountryCode(), item.getProductionDate(),
                item.getExpiryDate(), item.getTaskNetWeight(), item.getTaskGrossWeight(), item.getTaskVolume(),
                item.getTaskQty(), item.getPrice(), item.getCurrencyCode());
        if (!audit) {
            locoutJobTaskItemConvert.snapshot(sku, item);
            item.setPackSnapshot(snapshot.getPack());
            item.setTotalAmount(amount);
        }
    }

    void replace(String id, List<LocoutJobTaskItem> items, boolean edit) {
        if (edit) {
            remove(id);
        }
        items.forEach(item -> item.setLocoutJobId(id));
        OutboundChecks.saved(locoutJobTaskItemService.saveBatch(items));
    }

    void remove(String id) {
        OutboundChecks.updated(locoutJobTaskItemService.delete(Wrappers.<LocoutJobTaskItem>lambdaQuery().eq(LocoutJobTaskItem::getLocoutJobId, id)));
    }

    void status(List<LocoutJobTaskItem> tasks, LocoutStatusEnum status) {
        for (var task : tasks) {
            task.setLocoutStatus(status);
            OutboundChecks.updated(locoutJobTaskItemService.updateById(task));
        }
    }
}
