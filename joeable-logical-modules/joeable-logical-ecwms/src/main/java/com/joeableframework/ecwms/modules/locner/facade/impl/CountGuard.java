package com.joeableframework.ecwms.modules.locner.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocnerCountMethodEnum;
import com.joeableframework.ecwms.common.enums.LocnerCountStatusEnum;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCount;
import com.joeableframework.ecwms.modules.locner.service.ILocnerCountService;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 在库存事务的仓库行锁内检查盘点范围。盲盘按人员而非岗位隔离，同一人切换岗位仍然受限。 */
@Component
@RequiredArgsConstructor
public class CountGuard {

    private final ILocnerCountService countService;

    public void checkWrite(String warehouseId, String wareBinId) {
        if (countService.existsLockedBin(warehouseId, wareBinId)) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "该库位正在冻结盘点，不能变动库存");
        }
    }

    public boolean isBlind(String warehouseId) {
        var loginUser = SecurityUtil.requireLoginUser();
        return countService.exists(Wrappers.<LocnerCount>lambdaQuery()
                .eq(warehouseId != null, LocnerCount::getWarehouseId, warehouseId)
                .eq(LocnerCount::getCounterId, loginUser.getSysUserId())
                .eq(LocnerCount::getLocnerCountMethod, LocnerCountMethodEnum.BLIND)
                .isNull(LocnerCount::getParentCountId)
                .in(LocnerCount::getLocnerCountStatus, LocnerCountStatusEnum.PLANNED, LocnerCountStatusEnum.COUNTED));
    }

    public void checkRead(String warehouseId) {
        if (isBlind(warehouseId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "已领取盲盘任务，盘点结束前不能查询该仓账面信息");
        }
    }
}
