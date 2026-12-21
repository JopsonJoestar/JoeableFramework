package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CustomerDetail;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CustomerRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface CustomerConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "customerCode", source = "customerCode")
    @Mapping(target = "customerName", source = "customerName")
    @Mapping(target = "customerNameCn", source = "customerNameCn")
    @Mapping(target = "customerNameEn", source = "customerNameEn")
    @Mapping(target = "helpCode", source = "helpCode")
    @Mapping(target = "countryCode", source = "countryCode")
    @Mapping(target = "postalCode", source = "postalCode")
    @Mapping(target = "address", source = "address")
    @Mapping(target = "parentCustomerId", source = "parentCustomerId")
    @Mapping(target = "internal", source = "internal", defaultValue = "false")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    @Mapping(target = "remark", source = "remark")
    Customer toEntity(CustomerCreateParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "customerName", source = "customerName")
    @Mapping(target = "customerNameCn", source = "customerNameCn")
    @Mapping(target = "customerNameEn", source = "customerNameEn")
    @Mapping(target = "helpCode", source = "helpCode")
    @Mapping(target = "countryCode", source = "countryCode")
    @Mapping(target = "postalCode", source = "postalCode")
    @Mapping(target = "address", source = "address")
    @Mapping(target = "parentCustomerId", source = "parentCustomerId")
    @Mapping(target = "internal", source = "internal", defaultValue = "false")
    @Mapping(target = "remark", source = "remark")
    void toEntity(CustomerUpdateParam param, @MappingTarget Customer entity);

    @Mapping(target = "createName", ignore = true)
    @Mapping(target = "updateName", ignore = true)
    @Mapping(target = "customerTypes", ignore = true)
    CustomerRow toRow(Customer entity);

    @Mapping(target = "createName", ignore = true)
    @Mapping(target = "updateName", ignore = true)
    @Mapping(target = "customerTypes", ignore = true)
    @Mapping(target = "contacts", ignore = true)
    @Mapping(target = "banks", ignore = true)
    @Mapping(target = "relations", ignore = true)
    @Mapping(target = "sysOrgId", ignore = true)
    CustomerDetail toDetail(Customer entity);
}
