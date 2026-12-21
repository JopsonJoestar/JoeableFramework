package com.joeableframework.ecwms.modules.locout.facade.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionLineParam;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 作业写入先按仓库串行化，扫码、撤销和重试均使用当前身份重新检查可见范围。 */
@Component
@RequiredArgsConstructor
public class LocoutJobGuard {
    private final DataAccessScope dataAccessScope;
    private final StockCapacity stockCapacity;
    private final LocnerCountGuard locnerCountGuard;
    private final ILocoutJobService locoutJobService;
    private final IWareBinService wareBinService;

    public Warehouse readable(String warehouseId) {
        var warehouse = dataAccessScope.visibleWarehouse(warehouseId);
        locnerCountGuard.checkRead(warehouseId);
        return warehouse;
    }

    public Warehouse lock(String warehouseId) {
        var warehouse = stockCapacity.lockWarehouse(warehouseId);
        locnerCountGuard.checkRead(warehouseId);
        return warehouse;
    }

    public LocoutJob job(String warehouseId, String jobId) {
        var job = locoutJobService.getOptById(jobId).filter(it -> warehouseId.equals(it.getWarehouseId()))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "当前仓库没有该作业"));
        dataAccessScope.requireVisible(job.getSysOrgCode(), job.getCreateId());
        dataAccessScope.requireService(warehouseId, job.getEntrusterId());
        return job;
    }

    public WareBin scanBin(String warehouseId, String code) {
        var bins = wareBinService.listByScanCode(warehouseId, code, false);
        if (bins.size() != 1 || !Boolean.TRUE.equals(bins.getFirst().getEnabled())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "库位不存在、重复或已停用");
        }
        var bin = bins.getFirst();
        dataAccessScope.requireVisible(bin.getSysOrgCode(), bin.getCreateId());
        locnerCountGuard.checkWrite(warehouseId, bin.getWareBinId());
        return bin;
    }

    public static void requireVersion(Long expected, Long actual) {
        if (expected == null || !expected.equals(actual)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    public static Map<String, Long> versions(List<ExecutionLineParam> selected) {
        Map<String, Long> versions = new LinkedHashMap<>();
        for (var line : selected) {
            if (versions.put(line.getId(), line.getVersion()) != null) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "选择的明细重复");
            }
        }
        return versions;
    }
}
