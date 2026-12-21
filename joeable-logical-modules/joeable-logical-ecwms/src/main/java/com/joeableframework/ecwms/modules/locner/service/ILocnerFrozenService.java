package com.joeableframework.ecwms.modules.locner.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.FrozenPageQuery;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerFrozen;
import com.joeableframework.mybatisplus.service.ICrudService;

public interface ILocnerFrozenService extends ICrudService<LocnerFrozen> {

    PageResult<LocnerFrozen> listPage(FrozenPageQuery query);

    String getNextNumber(String warehouseCode, String timeZone);
}
