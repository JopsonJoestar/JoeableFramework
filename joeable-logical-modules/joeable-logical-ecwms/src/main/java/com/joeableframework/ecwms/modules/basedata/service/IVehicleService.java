package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehiclePageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Vehicle;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Optional;

public interface IVehicleService extends ICrudService<Vehicle> {

    PageResult<Vehicle> listPage(VehiclePageQuery query);

    Optional<Vehicle> getByIdForUpdate(String vehicleId);

    boolean existsByVehicleNo(String vehicleNo, String excludeVehicleId);

    boolean updateEnabledById(Vehicle vehicle, Boolean enabled);

    PageResult<BaseOption> listOptions(BaseOptionQuery query);

    Optional<Vehicle> getEnabledByNoForUpdate(String vehicleNo);
}
