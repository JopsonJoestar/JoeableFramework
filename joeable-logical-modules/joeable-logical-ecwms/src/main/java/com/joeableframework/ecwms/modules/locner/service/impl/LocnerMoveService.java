package com.joeableframework.ecwms.modules.locner.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.common.enums.LocnerMoveStatusEnum;
import com.joeableframework.ecwms.common.number.DocumentNumberGenerator;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MovePageQuery;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMove;
import com.joeableframework.ecwms.modules.locner.mapper.LocnerMoveMapper;
import com.joeableframework.ecwms.modules.locner.service.ILocnerMoveService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class LocnerMoveService extends CrudService<LocnerMoveMapper, LocnerMove> implements ILocnerMoveService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<LocnerMove> listPage(MovePageQuery query) {
        var filter = Wrappers.<LocnerMove>lambdaQuery()
                .eq(query.getWarehouseId() != null, LocnerMove::getWarehouseId, query.getWarehouseId())
                .like(StrUtil.isNotBlank(query.getKeyword()), LocnerMove::getLocnerMoveNo, query.getKeyword())
                .eq(query.getLocnerMoveStatus() != null, LocnerMove::getLocnerMoveStatus, query.getLocnerMoveStatus())
                .in(Boolean.TRUE.equals(query.getPending()), LocnerMove::getLocnerMoveStatus,
                        LocnerMoveStatusEnum.AUDITED, LocnerMoveStatusEnum.MOVING)
                .orderByDesc(LocnerMove::getCreateTime, LocnerMove::getLocnerMoveId);
        return listPage(query, filter);
    }

    @Override
    public String getNextNumber(String warehouseCode, String timeZone) {
        return DocumentNumberGenerator.next("MV", warehouseCode, timeZone, getBaseMapper()::selectLastNumber);
    }
}
