package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZoneCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZoneUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WareZoneRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface WareZoneConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "wareZoneCode", source = "wareZoneCode")
    @Mapping(target = "wareZoneName", source = "wareZoneName")
    @Mapping(target = "wareZoneMode", source = "wareZoneMode")
    @Mapping(target = "wareZoneType", source = "wareZoneType")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    WareZone toEntity(WareZoneCreateParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "wareZoneName", source = "wareZoneName")
    @Mapping(target = "wareZoneMode", source = "wareZoneMode")
    @Mapping(target = "wareZoneType", source = "wareZoneType")
    @Mapping(target = "remark", source = "remark")
    void toEntity(WareZoneUpdateParam param, @MappingTarget WareZone wareZone);

    WareZoneRow toRow(WareZone wareZone);
}
