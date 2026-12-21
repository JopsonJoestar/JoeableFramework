package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WarehouseRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface WarehouseConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "warehouseCode", source = "warehouseCode")
    @Mapping(target = "warehouseName", source = "warehouseName")
    @Mapping(target = "sysOrgId", source = "sysOrgId")
    @Mapping(target = "recordCode", source = "recordCode")
    @Mapping(target = "customsEmsNo", source = "customsEmsNo")
    @Mapping(target = "timeZone", source = "timeZone", defaultValue = "Asia/Shanghai")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    Warehouse toEntity(WarehouseCreateParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "warehouseName", source = "warehouseName")
    @Mapping(target = "sysOrgId", source = "sysOrgId")
    @Mapping(target = "recordCode", source = "recordCode")
    @Mapping(target = "customsEmsNo", source = "customsEmsNo")
    @Mapping(target = "timeZone", source = "timeZone")
    @Mapping(target = "remark", source = "remark")
    void toEntity(WarehouseUpdateParam param, @MappingTarget Warehouse warehouse);

    WarehouseRow toRow(Warehouse warehouse);
}
