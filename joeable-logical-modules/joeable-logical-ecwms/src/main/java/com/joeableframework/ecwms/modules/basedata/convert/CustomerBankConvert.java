package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerBankParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CustomerBankRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerBank;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface CustomerBankConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "bankNameCn", source = "bankNameCn")
    @Mapping(target = "bankNameEn", source = "bankNameEn")
    @Mapping(target = "accountNo", source = "accountNo")
    @Mapping(target = "accountNameCn", source = "accountNameCn")
    @Mapping(target = "accountNameEn", source = "accountNameEn")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "defaulted", source = "defaulted", defaultValue = "false")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    @Mapping(target = "remark", source = "remark")
    CustomerBank toEntity(CustomerBankParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "bankNameCn", source = "bankNameCn")
    @Mapping(target = "bankNameEn", source = "bankNameEn")
    @Mapping(target = "accountNameCn", source = "accountNameCn")
    @Mapping(target = "accountNameEn", source = "accountNameEn")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "defaulted", source = "defaulted", defaultValue = "false")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    @Mapping(target = "remark", source = "remark")
    void toEntity(CustomerBankParam param, @MappingTarget CustomerBank entity);

    @Mapping(target = "accountNo", ignore = true)
    CustomerBankRow toRow(CustomerBank entity);
}
