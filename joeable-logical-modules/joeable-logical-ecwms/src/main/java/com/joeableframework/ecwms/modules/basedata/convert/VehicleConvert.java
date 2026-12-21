package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehicleCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehicleUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.VehicleRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Vehicle;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface VehicleConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "vehicleNo", source = "vehicleNo")
    @Mapping(target = "vehicleType", source = "vehicleType")
    @Mapping(target = "companyName", source = "companyName")
    @Mapping(target = "driverName", source = "driverName")
    @Mapping(target = "driverIdCard", source = "driverIdCard")
    @Mapping(target = "driverPhone", source = "driverPhone")
    @Mapping(target = "vehicleWeight", source = "vehicleWeight")
    @Mapping(target = "weightUnit", source = "weightUnit")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    @Mapping(target = "remark", source = "remark")
    Vehicle toEntity(VehicleCreateParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "vehicleNo", source = "vehicleNo")
    @Mapping(target = "vehicleType", source = "vehicleType")
    @Mapping(target = "companyName", source = "companyName")
    @Mapping(target = "driverName", source = "driverName")
    @Mapping(target = "driverPhone", source = "driverPhone")
    @Mapping(target = "vehicleWeight", source = "vehicleWeight")
    @Mapping(target = "weightUnit", source = "weightUnit")
    @Mapping(target = "remark", source = "remark")
    void toEntity(VehicleUpdateParam param, @MappingTarget Vehicle entity);

    @Mapping(target = "createName", ignore = true)
    @Mapping(target = "updateName", ignore = true)
    @Mapping(target = "driverIdCard", ignore = true)
    VehicleRow toRow(Vehicle entity);
}
