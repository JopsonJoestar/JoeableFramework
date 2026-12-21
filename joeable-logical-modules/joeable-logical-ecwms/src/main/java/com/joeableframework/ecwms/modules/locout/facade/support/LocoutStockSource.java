package com.joeableframework.ecwms.modules.locout.facade.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuBarcode;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuPack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.service.ISkuBarcodeService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuPackService;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockOriginService;
import com.joeableframework.ecwms.modules.stock.service.IStockUsedService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** 核对出库任务的库存来源、占用、实扫条码及计量精度。 */
@Component
@RequiredArgsConstructor
public class LocoutStockSource {

    private final DataAccessScope dataAccessScope;
    private final LocnerCountGuard locnerCountGuard;
    private final IStockItemService stockItemService;
    private final IStockUsedService stockUsedService;
    private final IStockOriginService stockOriginService;
    private final ISkuBarcodeService skuBarcodeService;
    private final ISkuPackService skuPackService;
    private final IUnitService unitService;

    public StockItem stock(LocoutJob job, String stockId) {
        var row = stockItemService.getOptById(stockId)
                .filter(it -> job.getWarehouseId().equals(it.getWarehouseId()) && job.getEntrusterId().equals(it.getEntrusterId()))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "作业库存不存在"));
        dataAccessScope.requireVisible(row.getSysOrgCode(), row.getCreateId());
        locnerCountGuard.checkWrite(job.getWarehouseId(), row.getWareBinId());
        return row;
    }

    public StockOrigin origin(StockItem item) {
        var origin = stockOriginService.getOptById(item.getStockOriginId())
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "原始库存来源不存在"));
        dataAccessScope.requireVisible(origin.getSysOrgCode(), origin.getCreateId());
        return origin;
    }

    public StockItem held(LocoutJob job, String taskId, String stockId, String usedId, StockStageEnum stage, BigDecimal qty) {
        var row = stock(job, stockId);
        var used = stockUsedService.getOptById(usedId)
                .filter(it -> taskId.equals(it.getLocoutJobTaskItemId()) && stockId.equals(it.getStockItemId()))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_CONFLICT, "任务占用不匹配"));
        if (row.getStockStage() != stage || row.getQcStatus() != QcStatusEnum.NORMAL
                || used.getUsedQty().compareTo(qty) < 0 || row.getUsedQty().compareTo(qty) < 0
                || row.getStockQty().subtract(row.getFrozenQty()).compareTo(row.getUsedQty()) < 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "库存或本任务占用已变化，请重新选择");
        }
        return row;
    }

    public void checkSku(StockOrigin origin, String barcode) {
        if (barcode.equals(origin.getSkuCode())) {
            return;
        }
        var row = skuBarcodeService.getOneOpt(Wrappers.<SkuBarcode>lambdaQuery()
                .eq(SkuBarcode::getEntrusterId, origin.getEntrusterId()).eq(SkuBarcode::getSkuId, origin.getSkuId())
                .eq(SkuBarcode::getBarcode, barcode).eq(SkuBarcode::getEnabled, true))
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "实扫商品条码不匹配"));
        if (row.getSkuPackId() != null && !skuPackService.exists(Wrappers.<SkuPack>lambdaQuery().eq(SkuPack::getSkuPackId, row.getSkuPackId())
                .eq(SkuPack::getSkuId, origin.getSkuId()).eq(SkuPack::getPackId, origin.getPackId())
                .eq(SkuPack::getEnabled, true))) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "商品包装与库存不符");
        }
    }

    public int precision(String unit) {
        return unitService.getOneOpt(Wrappers.<Unit>lambdaQuery().eq(Unit::getUnitCode, unit))
                .map(Unit::getDecimalPlaces).orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "缺少单位精度"));
    }
}
