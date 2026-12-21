package com.joeableframework.ecwms.modules.locout.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocoutOrderStatusEnum;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.ExtFieldConfig;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.locin.facade.impl.InboundCatalog;
import com.joeableframework.ecwms.modules.locout.convert.LocoutOrderConvert;
import com.joeableframework.ecwms.modules.locout.convert.LocoutOrderItemConvert;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderItemParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutOrderDetail;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutOrder;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutOrderItem;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobTaskItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutOrderItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** 出库订单的商品快照、扩展属性、明细进度与按单位合计。 */
@Component
@RequiredArgsConstructor
class LocoutOrderLines {

    private final BaseAccess access;
    private final ICustomerService customerService;
    private final IWarehouseService warehouseService;
    private final ILocoutOrderItemService locoutOrderItemService;
    private final LocoutOrderConvert locoutOrderConvert;
    private final LocoutOrderItemConvert locoutOrderItemConvert;
    private final InboundCatalog catalog;
    private final OutboundAttributes attributes;
    private final ILocoutJobTaskItemService locoutJobTaskItemService;

    List<LocoutOrderItem> list(String id) {
        return locoutOrderItemService.list(Wrappers.<LocoutOrderItem>lambdaQuery().eq(LocoutOrderItem::getLocoutOrderId, id)
                .orderByAsc(LocoutOrderItem::getLineNo));
    }

    List<LocoutOrderDetail> rows(List<LocoutOrder> headers, boolean detail, boolean edit) {
        if (headers.isEmpty()) {
            return List.of();
        }
        var ids = headers.stream().map(LocoutOrder::getLocoutOrderId).toList();
        var lines = locoutOrderItemService.list(Wrappers.<LocoutOrderItem>lambdaQuery()
                .in(LocoutOrderItem::getLocoutOrderId, ids).orderByAsc(LocoutOrderItem::getLineNo));
        var grouped = lines.stream().collect(Collectors.groupingBy(LocoutOrderItem::getLocoutOrderId));
        var customerIds = Stream.concat(headers.stream().flatMap(h -> Stream.of(h.getEntrusterId(), h.getCarrierId())),
                        lines.stream().map(LocoutOrderItem::getShipperId)).filter(Objects::nonNull).distinct().toList();
        var customers = customerService.listIdentitiesByIds(customerIds).stream()
                .collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
        var warehouseIds = headers.stream().map(LocoutOrder::getWarehouseId).distinct().toList();
        var warehouses = warehouseService.listByIds(warehouseIds).stream()
                .collect(Collectors.toMap(Warehouse::getWarehouseId, Warehouse::getWarehouseName));
        var active = locoutJobTaskItemService.list(Wrappers.<LocoutJobTaskItem>lambdaQuery()
                        .in(LocoutJobTaskItem::getLocoutOrderItemId, lines.stream().map(LocoutOrderItem::getLocoutOrderItemId).toList())
                        .notIn(LocoutJobTaskItem::getLocoutStatus, LocoutStatusEnum.DRAFT, LocoutStatusEnum.VOID))
                .stream().collect(Collectors.groupingBy(LocoutJobTaskItem::getLocoutOrderItemId));
        var rows = headers.stream().map(header -> {
            var data = locoutOrderConvert.toDetail(header);
            data.setWarehouseName(warehouses.get(header.getWarehouseId()));
            data.setEntrusterName(customers.get(header.getEntrusterId()));
            data.setCarrierName(customers.get(header.getCarrierId()));
            var items = grouped.getOrDefault(header.getLocoutOrderId(), List.of());
            if (detail) {
                data.setLocoutExtJson(attributes.basic(header.getEntrusterId(), header.getLocoutExtJson(), edit));
            }
            List<ExtFieldConfig> configs = detail ? attributes.items(header.getEntrusterId()) : List.of();
            var itemRows = items.stream().map(item -> {
                var row = locoutOrderItemConvert.toRow(item);
                if (detail) {
                    row.setShipperName(customers.get(item.getShipperId()));
                    row.setPackSnapshot(catalog.readPack(item.getPackSnapshot()));
                    row.setPackName(row.getPackSnapshot().getPackName());
                    row.setItemExtJson(attributes.read(item.getItemExtJson(), configs, edit));
                }
                var tasks = active.getOrDefault(item.getLocoutOrderItemId(), List.of());
                row.setAvailableQty(item.getOrderQty().subtract(item.getTaskQty()));
                row.setPlanQty(OutboundTotals.sum(tasks, LocoutJobTaskItem::getPlanQty));
                row.setPickQty(OutboundTotals.sum(tasks, LocoutJobTaskItem::getPickQty));
                row.setReviewQty(OutboundTotals.sum(tasks, LocoutJobTaskItem::getReviewQty));
                row.setLoadQty(OutboundTotals.sum(tasks, LocoutJobTaskItem::getLoadQty));
                return row;
            }).toList();
            if (detail) {
                data.setItems(itemRows);
            }
            data.setTotals(OutboundTotals.order(itemRows));
            return data;
        }).toList();
        access.fillAudit(rows);
        return rows;
    }

    List<LocoutOrderItem> prepare(LocoutOrder header, List<LocoutOrderItemParam> params) {
        String id = header.getLocoutOrderId();
        var previous = id == null ? new java.util.HashMap<String, LocoutOrderItem>()
                : list(id).stream().collect(Collectors.toMap(LocoutOrderItem::getLocoutOrderItemId, Function.identity()));
        var configs = attributes.items(header.getEntrusterId());
        var items = new ArrayList<LocoutOrderItem>();
        for (var input : params) {
            var item = locoutOrderItemConvert.toEntity(input);
            var original = previous.remove(input.getLocoutOrderItemId());
            if (input.getLocoutOrderItemId() != null && original == null) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "明细重复或不属于当前单据");
            }
            item.setEntrusterId(header.getEntrusterId());
            item.setLineNo(items.size() + 1);
            item.setSysOrgCode(header.getSysOrgCode());
            item.setLocoutStatus(LocoutOrderStatusEnum.DRAFT);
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

    void validate(LocoutOrderItem item, boolean audit) {
        if (item.getQcStatus() == QcStatusEnum.DEFECTIVE) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "仅允许合格品出库");
        }
        item.setQcStatus(QcStatusEnum.NORMAL);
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
            locoutOrderItemConvert.snapshot(sku, item);
            item.setPackSnapshot(snapshot.getPack());
            item.setTotalAmount(amount);
        }
    }

    void replace(String id, List<LocoutOrderItem> items, boolean edit) {
        if (edit) {
            remove(id);
        }
        items.forEach(item -> item.setLocoutOrderId(id));
        OutboundChecks.saved(locoutOrderItemService.saveBatch(items));
    }

    void remove(String id) {
        OutboundChecks.updated(locoutOrderItemService.delete(Wrappers.<LocoutOrderItem>lambdaQuery().eq(LocoutOrderItem::getLocoutOrderId, id)));
    }

    void status(String orderId, LocoutOrderStatusEnum status) {
        var items = list(orderId);
        items.forEach(item -> item.setLocoutStatus(status));
        OutboundChecks.updated(locoutOrderItemService.updateBatchById(items));
    }
}
