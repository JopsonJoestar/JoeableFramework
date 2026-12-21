package com.joeableframework.ecwms.modules.locout.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LoadItemRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LoadRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoad;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ILocoutLoadService extends ICrudService<LocoutLoad> {

    PageResult<LoadRow> listLoads(ExecutionPageQuery query);

    List<LoadItemRow> listLoadItems(String id);

    String getNextNumber(String warehouseCode, String timeZone);
}
