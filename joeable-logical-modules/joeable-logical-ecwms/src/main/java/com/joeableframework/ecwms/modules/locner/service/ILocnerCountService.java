package com.joeableframework.ecwms.modules.locner.service;

import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCount;
import com.joeableframework.mybatisplus.service.ICrudService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.LocnerCountPageQuery;

import java.util.List;

public interface ILocnerCountService extends ICrudService<LocnerCount> {

    PageResult<LocnerCount> listPage(LocnerCountPageQuery query);

    String getNextNumber(Warehouse warehouse);

    List<String> listChangedStockIds(LocnerCount count);

    boolean existsLockedBin(String warehouseId, String wareBinId);
}
