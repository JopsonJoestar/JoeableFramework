package com.joeableframework.ecwms.modules.basedata.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehousePageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WarehouseRow;

public interface IWarehouseFacade {

    R<PageResult<WarehouseRow>> doPageGrid(WarehousePageQuery query);

    R<WarehouseRow> doGetById(String warehouseId);

    R<String> doCreate(WarehouseCreateParam param);

    R<String> doUpdateById(WarehouseUpdateParam param);

    R<Boolean> doEnabledById(WarehouseEnabledParam param);

    R<Void> doDeleteById(WarehouseDeleteParam param);

    R<PageResult<BaseOption>> doOptions(BaseOptionQuery query);
}
