package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerRelationParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CustomerRelationRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRelation;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface CustomerRelationConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "customerId", source = "customerId")
    @Mapping(target = "customerType", source = "customerType")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    @Mapping(target = "remark", source = "remark")
    CustomerRelation toEntity(CustomerRelationParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "customerId", source = "customerId")
    @Mapping(target = "customerType", source = "customerType")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    @Mapping(target = "remark", source = "remark")
    void toEntity(CustomerRelationParam param, @MappingTarget CustomerRelation entity);

    @Mapping(target = "own", ignore = true)
    CustomerRelationRow toRow(CustomerRelation entity);
}
