package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseEntrusterParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WarehouseEntrusterRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WarehouseEntruster;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface WarehouseEntrusterConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    @Mapping(target = "remark", source = "remark")
    WarehouseEntruster toEntity(WarehouseEntrusterParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    void toEntity(WarehouseEntrusterParam param, @MappingTarget WarehouseEntruster warehouseEntruster);

    WarehouseEntrusterRow toRow(WarehouseEntruster warehouseEntruster);
}
