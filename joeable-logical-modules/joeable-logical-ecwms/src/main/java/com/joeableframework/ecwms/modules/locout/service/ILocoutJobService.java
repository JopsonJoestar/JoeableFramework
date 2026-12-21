package com.joeableframework.ecwms.modules.locout.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Optional;

public interface ILocoutJobService extends ICrudService<LocoutJob> {

    PageResult<LocoutJob> listPage(LocoutJobPageQuery query);

    String getNextNumber(String warehouseCode, String timeZone);

    Optional<LocoutJob> getByIdForUpdate(String locoutJobId);

    boolean clearWave(LocoutJob job);
}
