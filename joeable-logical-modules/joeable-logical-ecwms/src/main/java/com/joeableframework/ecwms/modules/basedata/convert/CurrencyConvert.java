package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CurrencyCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CurrencyUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CurrencyRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Currency;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface CurrencyConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "currencyName", source = "currencyName")
    @Mapping(target = "currencyNameEn", source = "currencyNameEn")
    @Mapping(target = "isoCode", source = "isoCode")
    @Mapping(target = "isoNumeric", source = "isoNumeric")
    @Mapping(target = "currencySymbol", source = "currencySymbol")
    @Mapping(target = "decimalPlaces", source = "decimalPlaces")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    Currency toEntity(CurrencyCreateParam param);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "currencyName", source = "currencyName")
    @Mapping(target = "currencyNameEn", source = "currencyNameEn")
    @Mapping(target = "isoCode", source = "isoCode")
    @Mapping(target = "isoNumeric", source = "isoNumeric")
    @Mapping(target = "currencySymbol", source = "currencySymbol")
    @Mapping(target = "decimalPlaces", source = "decimalPlaces")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "remark", source = "remark")
    void toEntity(CurrencyUpdateParam param, @MappingTarget Currency currency);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "currencyName", source = "currencyName")
    @Mapping(target = "currencyNameEn", source = "currencyNameEn")
    @Mapping(target = "isoCode", source = "isoCode")
    @Mapping(target = "isoNumeric", source = "isoNumeric")
    @Mapping(target = "currencySymbol", source = "currencySymbol")
    @Mapping(target = "decimalPlaces", source = "decimalPlaces")
    void toEntity(CurrencyCreateParam param, @MappingTarget Currency currency);

    @Mapping(target = "createName", ignore = true)
    @Mapping(target = "updateName", ignore = true)
    CurrencyRow toRow(Currency currency);
}
