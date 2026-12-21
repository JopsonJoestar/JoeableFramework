package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehousePageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.mybatisplus.service.ICrudService;

public interface IWarehouseService extends ICrudService<Warehouse> {

    boolean existsInboundReference(String warehouseId);

    PageResult<Warehouse> listPage(WarehousePageQuery query);

    boolean updateEnabledById(Warehouse warehouse, Boolean enabled);

    boolean existsByWarehouseCode(String warehouseCode);

    PageResult<BaseOption> listOptions(BaseOptionQuery query);
}
