package com.joeableframework.ecwms.modules.locin.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuBarcodeQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuScanResult;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.facade.ISkuFacade;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.locin.convert.ReceiptConvert;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.BinScan;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.TaskScan;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobTaskItemService;
import com.joeableframework.ecwms.modules.locin.service.ReceiptMeasure;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Web 与手持共用的条码解析，实物托盘只匹配本作业，商品条码按委托人解析。 */
@Component
@RequiredArgsConstructor
public class InboundScan {

    private final BaseAccess baseAccess;
    private final ISkuFacade skuFacade;
    private final ILocinJobTaskItemService locinJobTaskItemService;
    private final ICustomerService customerService;
    private final IWareBinService wareBinService;
    private final ReceiptConvert receiptConvert;
    private final ReceiptMeasure receiptMeasure;

    public SkuScanResult scanProduct(LocinJob job, String barcode) {
        var query = new SkuBarcodeQuery();
        query.setEntrusterId(job.getEntrusterId());
        query.setWarehouseId(job.getWarehouseId());
        query.setBarcode(barcode);
        return skuFacade.doGetByBarcode(query).getData();
    }

    public BinScan scanBin(String warehouseId, String barcode) {
        baseAccess.requireWarehouse(warehouseId);
        var matches = wareBinService.list(Wrappers.<WareBin>lambdaQuery().eq(WareBin::getWarehouseId, warehouseId)
                .eq(WareBin::getEnabled, true)
                .and(it -> it.eq(WareBin::getWareBinBarcode, barcode).or().eq(WareBin::getWareBinCode, barcode)));
        if (matches.size() != 1) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "未找到唯一的有效库位，请检查编码或条码");
        }
        return receiptConvert.toBin(matches.getFirst());
    }

    public List<TaskScan> scan(LocinJob job, String barcode, String palletNo) {
        if (job.getLocinStatus() != LocinStatusEnum.AUDITED && job.getLocinStatus() != LocinStatusEnum.RECEIVING) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "作业未审核或已完成收货");
        }
        var sku = barcode == null ? null : scanProduct(job, barcode);
        var query = Wrappers.<LocinJobTaskItem>lambdaQuery().eq(LocinJobTaskItem::getLocinJobId, job.getLocinJobId())
                .eq(palletNo != null, LocinJobTaskItem::getPalletNo, palletNo);
        if (sku != null) {
            query.eq(LocinJobTaskItem::getSkuId, sku.getSkuId()).eq(LocinJobTaskItem::getPackId, sku.getPackId());
        }
        var rows = locinJobTaskItemService.list(query.orderByAsc(LocinJobTaskItem::getLineNo)).stream()
                .filter(row -> !Boolean.TRUE.equals(row.getForced()) && row.getTaskQty().compareTo(
                        Objects.requireNonNullElse(row.getActQty(), BigDecimal.ZERO)) > 0).toList();
        if (rows.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "未找到待收任务，请核对作业、包装或托盘是否已经收完");
        }
        var names = customerService.listByIds(rows.stream().map(LocinJobTaskItem::getShipperId).distinct().toList())
                .stream().collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
        var precisions = new HashMap<String, Integer>();
        return rows.stream().map(task -> {
            var result = receiptConvert.toScan(task);
            result.setPieceQuantity(receiptMeasure.factor(task));
            result.setShipperName(names.get(task.getShipperId()));
            result.setDecimalPlaces(precisions.computeIfAbsent(task.getQtyUnit(), unit -> baseAccess.unit(unit).getDecimalPlaces()));
            result.setQuantity(sku == null ? task.getTaskQty().subtract(Objects.requireNonNullElse(task.getActQty(),
                    BigDecimal.ZERO)) : sku.getQuantity());
            return result;
        }).toList();
    }
}
