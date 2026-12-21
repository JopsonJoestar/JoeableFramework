package com.joeableframework.ecwms.modules.basedata.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehiclePageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Vehicle;
import com.joeableframework.ecwms.modules.basedata.mapper.VehicleMapper;
import com.joeableframework.ecwms.modules.basedata.service.IVehicleService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class VehicleService extends CrudService<VehicleMapper, Vehicle> implements IVehicleService {

    @Override
    public PageResult<Vehicle> listPage(VehiclePageQuery query) {
        var filter = Wrappers.<Vehicle>lambdaQuery()
                .apply(StrUtil.isNotBlank(query.getVehicleNo()), "LOCATE({0}, vehicle_no) > 0", query.getVehicleNo())
                .eq(query.getVehicleType() != null, Vehicle::getVehicleType, query.getVehicleType())
                .apply(StrUtil.isNotBlank(query.getCompanyName()), "LOCATE({0}, company_name) > 0", query.getCompanyName())
                .apply(StrUtil.isNotBlank(query.getDriverName()), "LOCATE({0}, driver_name) > 0", query.getDriverName())
                .apply(StrUtil.isNotBlank(query.getDriverPhone()), "LOCATE({0}, driver_phone) > 0", query.getDriverPhone())
                .eq(query.getEnabled() != null, Vehicle::getEnabled, query.getEnabled())
                .ge(query.getCreateStart() != null, Vehicle::getCreateTime, query.getCreateStart())
                .orderByDesc(Vehicle::getCreateTime, Vehicle::getVehicleId);
        if (query.getCreateEnd() != null) {
            filter.lt(Vehicle::getCreateTime, query.getCreateEnd().plusDays(1));
        }
        return listPage(query, filter);
    }

    @Override
    public Optional<Vehicle> getByIdForUpdate(String vehicleId) {
        return getOneOpt(Wrappers.<Vehicle>lambdaQuery()
                .eq(Vehicle::getVehicleId, vehicleId)
                .last("FOR UPDATE"));
    }

    @Override
    public boolean existsByVehicleNo(String vehicleNo, String excludeVehicleId) {
        return exists(Wrappers.<Vehicle>lambdaQuery()
                .eq(Vehicle::getVehicleNo, vehicleNo)
                .ne(excludeVehicleId != null, Vehicle::getVehicleId, excludeVehicleId));
    }

    @Override
    public boolean updateEnabledById(Vehicle vehicle, Boolean enabled) {
        return updateFieldsById(vehicle, fields -> fields.set(Vehicle::getEnabled, enabled));
    }

    @Override
    public PageResult<BaseOption> listOptions(BaseOptionQuery query) {
        var page = getBaseMapper().selectOptions(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public Optional<Vehicle> getEnabledByNoForUpdate(String vehicleNo) {
        return getOneOpt(Wrappers.<Vehicle>lambdaQuery()
                .eq(Vehicle::getVehicleNo, vehicleNo).eq(Vehicle::getEnabled, true).last("FOR UPDATE"));
    }
}
