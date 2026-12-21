package com.joeableframework.ecwms.modules.locout.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuBarcode;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuPack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.basedata.service.ISkuBarcodeService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuPackService;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.locner.facade.impl.CountGuard;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionLineParam;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockOriginService;
import com.joeableframework.ecwms.modules.stock.service.IStockUsedService;
import com.joeableframework.ecwms.modules.stock.service.StockCapacity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 作业写入先按仓库串行化，扫码、撤销和重试均使用当前身份重新检查可见范围。 */
@Component
@RequiredArgsConstructor
class OutboundExecution {
    private final BaseAccess access;
    private final StockCapacity stockCapacity;
    private final CountGuard countGuard;
    private final ILocoutJobService locoutJobService;
    private final IStockItemService stockItemService;
    private final IStockUsedService stockUsedService;
    private final IStockOriginService stockOriginService;
    private final IWareBinService wareBinService;
    private final ISkuBarcodeService skuBarcodeService;
    private final ISkuPackService skuPackService;
    private final IUnitService unitService;

    Warehouse readable(String warehouseId) {
        var warehouse = access.visibleWarehouse(warehouseId);
        countGuard.checkRead(warehouseId);
        return warehouse;
    }

    Warehouse lock(String warehouseId) {
        var warehouse = stockCapacity.lockWarehouse(warehouseId);
        countGuard.checkRead(warehouseId);
        return warehouse;
    }

    LocoutJob job(String warehouseId, String jobId) {
        var job = locoutJobService.getOptById(jobId).filter(it -> warehouseId.equals(it.getWarehouseId()))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "当前仓库没有该作业"));
        access.requireVisible(job.getSysOrgCode(), job.getCreateId());
        access.requireService(warehouseId, job.getEntrusterId());
        return job;
    }

    StockItem stock(LocoutJob job, String stockId) {
        var row = stockItemService.getOptById(stockId)
                .filter(it -> job.getWarehouseId().equals(it.getWarehouseId()) && job.getEntrusterId().equals(it.getEntrusterId()))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "作业库存不存在"));
        access.requireVisible(row.getSysOrgCode(), row.getCreateId());
        countGuard.checkWrite(job.getWarehouseId(), row.getWareBinId());
        return row;
    }

    StockOrigin origin(StockItem item) {
        var origin = stockOriginService.getOptById(item.getStockOriginId())
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "原始库存来源不存在"));
        access.requireVisible(origin.getSysOrgCode(), origin.getCreateId());
        return origin;
    }

    StockItem held(LocoutJob job, String taskId, String stockId, String usedId, StockStageEnum stage, BigDecimal qty) {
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

    WareBin scanBin(String warehouseId, String code) {
        var bins = wareBinService.list(Wrappers.<WareBin>lambdaQuery().eq(WareBin::getWarehouseId, warehouseId)
                .and(it -> it.eq(WareBin::getWareBinCode, code).or().eq(WareBin::getWareBinBarcode, code)));
        if (bins.size() != 1 || !Boolean.TRUE.equals(bins.getFirst().getEnabled())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "库位不存在、重复或已停用");
        }
        var bin = bins.getFirst();
        access.requireVisible(bin.getSysOrgCode(), bin.getCreateId());
        countGuard.checkWrite(warehouseId, bin.getWareBinId());
        return bin;
    }

    void checkSku(StockOrigin origin, String barcode) {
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

    int precision(String unit) {
        return unitService.getOneOpt(Wrappers.<Unit>lambdaQuery().eq(Unit::getUnitCode, unit))
                .map(Unit::getDecimalPlaces).orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "缺少单位精度"));
    }

    static void requireVersion(Long expected, Long actual) {
        if (expected == null || !expected.equals(actual)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    static Map<String, Long> versions(List<ExecutionLineParam> selected) {
        Map<String, Long> versions = new LinkedHashMap<>();
        for (var line : selected) {
            if (versions.put(line.getId(), line.getVersion()) != null) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "选择的明细重复");
            }
        }
        return versions;
    }
}
