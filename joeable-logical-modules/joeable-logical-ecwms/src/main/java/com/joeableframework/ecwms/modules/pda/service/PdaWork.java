package com.joeableframework.ecwms.modules.pda.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** 在单表查询上应用组织与本人数据范围，避免向手持端暴露完整单据和人员资料。 */
@Service
@RequiredArgsConstructor
public class PdaWork {

    private final IWarehouseService warehouseService;
    private final ILocinJobService locinJobService;

    @DataScope(selfWithinOrg = true)
    public List<Warehouse> warehouses() {
        return warehouseService.list(Wrappers.<Warehouse>lambdaQuery().eq(Warehouse::getEnabled, true)
                .orderByAsc(Warehouse::getWarehouseCode));
    }

    @DataScope(selfWithinOrg = true)
    public LocinJob scan(String warehouseId, String locinJobNo) {
        return locinJobService.getOneOpt(Wrappers.<LocinJob>lambdaQuery()
                .eq(LocinJob::getWarehouseId, warehouseId).eq(LocinJob::getLocinJobNo, locinJobNo)
                .notIn(LocinJob::getLocinStatus, LocinStatusEnum.DRAFT, LocinStatusEnum.VOID))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "没有找到已审核作业"));
    }
}
