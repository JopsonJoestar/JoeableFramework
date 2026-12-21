package com.joeableframework.ecwms.modules.basedata.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehicleCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehicleDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehicleEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehiclePageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehicleUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.VehicleRow;

public interface IVehicleFacade {

    PageResult<VehicleRow> doPageGrid(VehiclePageQuery query);

    VehicleRow doGetById(String vehicleId);

    R<String> doCreate(VehicleCreateParam param);

    R<String> doUpdateById(VehicleUpdateParam param);

    R<Boolean> doEnabledById(VehicleEnabledParam param);

    R<Void> doDeleteById(VehicleDeleteParam param);

    String doIdentity(String vehicleId);

    R<PageResult<BaseOption>> doOptions(BaseOptionQuery query);
}
