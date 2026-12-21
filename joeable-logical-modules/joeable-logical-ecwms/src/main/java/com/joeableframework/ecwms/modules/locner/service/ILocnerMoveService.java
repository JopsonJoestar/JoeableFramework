package com.joeableframework.ecwms.modules.locner.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MovePageQuery;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMove;
import com.joeableframework.mybatisplus.service.ICrudService;

public interface ILocnerMoveService extends ICrudService<LocnerMove> {

    PageResult<LocnerMove> listPage(MovePageQuery query);

    String getNextNumber(String warehouseCode, String timeZone);
}
