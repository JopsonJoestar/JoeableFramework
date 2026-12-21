package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZonePageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface IWareZoneService extends ICrudService<WareZone> {

    PageResult<WareZone> listPage(WareZonePageQuery query);

    boolean updateEnabledById(WareZone wareZone, Boolean enabled);

    boolean existsByWarehouseIdAndWareZoneCode(String warehouseId, String wareZoneCode);

    boolean existsByWarehouseId(String warehouseId);

    PageResult<BaseOption> listOptions(BaseOptionQuery query);

    List<WareZone> listByWarehouse(String warehouseId, boolean lock);
}
