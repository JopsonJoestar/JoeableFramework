package com.joeableframework.ecwms.modules.locin.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.ExtFieldConfig;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.locin.convert.LocinJobConvert;
import com.joeableframework.ecwms.modules.locin.convert.LocinJobTaskItemConvert;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobTaskItemParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinJobDetail;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobTaskItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** 入库作业的商品快照、扩展属性、明细进度与按单位合计。 */
@Component
@RequiredArgsConstructor
class LocinJobLines {

    private final BaseAccess access;
    private final ICustomerService customerService;
    private final IWarehouseService warehouseService;
    private final ILocinJobTaskItemService locinJobTaskItemService;
    private final LocinJobConvert locinJobConvert;
    private final LocinJobTaskItemConvert locinJobTaskItemConvert;
    private final InboundCatalog catalog;
    private final InboundAttributes attributes;

    List<LocinJobTaskItem> list(String id) {
        return locinJobTaskItemService.list(Wrappers.<LocinJobTaskItem>lambdaQuery().eq(LocinJobTaskItem::getLocinJobId, id)
                .orderByAsc(LocinJobTaskItem::getLineNo));
    }

    List<LocinJobDetail> rows(List<LocinJob> headers, boolean detail, boolean edit) {
        if (headers.isEmpty()) {
            return List.of();
        }
        var ids = headers.stream().map(LocinJob::getLocinJobId).toList();
        var lines = locinJobTaskItemService.list(Wrappers.<LocinJobTaskItem>lambdaQuery()
                .in(LocinJobTaskItem::getLocinJobId, ids).orderByAsc(LocinJobTaskItem::getLineNo));
        var grouped = lines.stream().collect(Collectors.groupingBy(LocinJobTaskItem::getLocinJobId));
        var customerIds = Stream.concat(headers.stream().flatMap(h -> Stream.of(h.getEntrusterId(), h.getSupplierId())),
                        lines.stream().map(LocinJobTaskItem::getShipperId)).filter(Objects::nonNull).distinct().toList();
        var customers = customerService.listIdentitiesByIds(customerIds).stream()
                .collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
        var warehouseIds = headers.stream().map(LocinJob::getWarehouseId).distinct().toList();
        var warehouses = warehouseService.listByIds(warehouseIds).stream()
                .collect(Collectors.toMap(Warehouse::getWarehouseId, Warehouse::getWarehouseName));
        var rows = headers.stream().map(header -> {
            var data = locinJobConvert.toDetail(header);
            data.setWarehouseName(warehouses.get(header.getWarehouseId()));
            data.setEntrusterName(customers.get(header.getEntrusterId()));
            data.setSupplierName(customers.get(header.getSupplierId()));
            var items = grouped.getOrDefault(header.getLocinJobId(), List.of());
            if (detail) {
                data.setLocinExtJson(attributes.basic(header.getEntrusterId(), header.getLocinExtJson(), edit));
            }
            List<ExtFieldConfig> configs = detail ? attributes.items(header.getEntrusterId()) : List.of();
            var itemRows = items.stream().map(item -> {
                var row = locinJobTaskItemConvert.toRow(item);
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
            data.setTotals(InboundTotals.job(items));
            return data;
        }).toList();
        access.fillAudit(rows);
        return rows;
    }

    List<LocinJobTaskItem> prepare(LocinJob header, List<LocinJobTaskItemParam> params) {
        String id = header.getLocinJobId();
        var previous = id == null ? new java.util.HashMap<String, LocinJobTaskItem>()
                : list(id).stream().collect(Collectors.toMap(LocinJobTaskItem::getLocinJobTaskItemId, Function.identity()));
        var configs = attributes.items(header.getEntrusterId());
        var items = new ArrayList<LocinJobTaskItem>();
        for (var input : params) {
            var item = locinJobTaskItemConvert.toEntity(input);
            var original = previous.remove(input.getLocinJobTaskItemId());
            if (input.getLocinJobTaskItemId() != null && original == null) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "明细重复或不属于当前单据");
            }
            item.setEntrusterId(header.getEntrusterId());
            item.setLineNo(items.size() + 1);
            item.setSysOrgCode(header.getSysOrgCode());
            item.setLocinStatus(LocinStatusEnum.DRAFT);
            item.setForced(false);
            item.setShortQty(BigDecimal.ZERO);
            item.setActPiece(BigDecimal.ZERO);
            item.setActQty(BigDecimal.ZERO);
            item.setActVolume(BigDecimal.ZERO);
            item.setActNetWeight(BigDecimal.ZERO);
            item.setActGrossWeight(BigDecimal.ZERO);
            item.setPutPiece(BigDecimal.ZERO);
            item.setPutQty(BigDecimal.ZERO);
            item.setPutVolume(BigDecimal.ZERO);
            item.setPutNetWeight(BigDecimal.ZERO);
            item.setPutGrossWeight(BigDecimal.ZERO);
            validate(item, false);
            attributes.merge(original == null ? null : original.getItemExtJson(), input.getItemExtJson(), configs,
                    item::setItemExtJson);
            items.add(item);
        }
        return items;
    }

    void validate(LocinJobTaskItem item, boolean audit) {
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
            locinJobTaskItemConvert.snapshot(sku, item);
            item.setPackSnapshot(snapshot.getPack());
            item.setTotalAmount(amount);
            if (item.getCountryCode() == null) {
                item.setCountryCode(sku.getCountryCode());
            }
        }
    }

    void replace(String id, List<LocinJobTaskItem> items, boolean edit) {
        if (edit) {
            remove(id);
        }
        items.forEach(item -> item.setLocinJobId(id));
        InboundChecks.saved(locinJobTaskItemService.saveBatch(items));
    }

    void remove(String id) {
        InboundChecks.updated(locinJobTaskItemService.delete(Wrappers.<LocinJobTaskItem>lambdaQuery().eq(LocinJobTaskItem::getLocinJobId, id)));
    }

    void status(List<LocinJobTaskItem> tasks, LocinStatusEnum status) {
        for (var task : tasks) {
            task.setLocinStatus(status);
            InboundChecks.updated(locinJobTaskItemService.updateById(task));
        }
    }
}
