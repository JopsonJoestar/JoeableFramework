package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerContactParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CustomerContactRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerContact;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface CustomerContactConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "contactName", source = "contactName")
    @Mapping(target = "contactNameEn", source = "contactNameEn")
    @Mapping(target = "gender", source = "gender")
    @Mapping(target = "duty", source = "duty")
    @Mapping(target = "phone", source = "phone")
    @Mapping(target = "mobile", source = "mobile")
    @Mapping(target = "fax", source = "fax")
    @Mapping(target = "email", source = "email")
    @Mapping(target = "remark", source = "remark")
    CustomerContact toEntity(CustomerContactParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "contactName", source = "contactName")
    @Mapping(target = "contactNameEn", source = "contactNameEn")
    @Mapping(target = "gender", source = "gender")
    @Mapping(target = "duty", source = "duty")
    @Mapping(target = "phone", source = "phone")
    @Mapping(target = "mobile", source = "mobile")
    @Mapping(target = "fax", source = "fax")
    @Mapping(target = "email", source = "email")
    @Mapping(target = "remark", source = "remark")
    void toEntity(CustomerContactParam param, @MappingTarget CustomerContact entity);

    CustomerContactRow toRow(CustomerContact entity);
}
