package com.joeableframework.ecwms.modules.locin.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinWorkPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Optional;

public interface ILocinJobService extends ICrudService<LocinJob> {

    PageResult<LocinJob> listPage(LocinJobPageQuery query);

    PageResult<LocinJob> listPending(LocinWorkPageQuery query);

    String getNextNumber(String warehouseCode, String timeZone);

    Optional<LocinJob> getByIdForUpdate(String locinJobId);
}
