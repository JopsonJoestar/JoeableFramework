package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CountryCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CountryUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CountryRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Country;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface CountryConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "countryCode", source = "countryCode")
    @Mapping(target = "countryName", source = "countryName")
    @Mapping(target = "countryNameEn", source = "countryNameEn")
    @Mapping(target = "isoAlpha2", source = "isoAlpha2")
    @Mapping(target = "isoAlpha3", source = "isoAlpha3")
    @Mapping(target = "isoNumeric", source = "isoNumeric")
    @Mapping(target = "helpCode", source = "helpCode")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    Country toEntity(CountryCreateParam param);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "countryName", source = "countryName")
    @Mapping(target = "countryNameEn", source = "countryNameEn")
    @Mapping(target = "isoAlpha2", source = "isoAlpha2")
    @Mapping(target = "isoAlpha3", source = "isoAlpha3")
    @Mapping(target = "isoNumeric", source = "isoNumeric")
    @Mapping(target = "helpCode", source = "helpCode")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "remark", source = "remark")
    void toEntity(CountryUpdateParam param, @MappingTarget Country country);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "countryName", source = "countryName")
    @Mapping(target = "countryNameEn", source = "countryNameEn")
    @Mapping(target = "isoAlpha2", source = "isoAlpha2")
    @Mapping(target = "isoAlpha3", source = "isoAlpha3")
    @Mapping(target = "isoNumeric", source = "isoNumeric")
    void toEntity(CountryCreateParam param, @MappingTarget Country country);

    @Mapping(target = "createName", ignore = true)
    @Mapping(target = "updateName", ignore = true)
    CountryRow toRow(Country country);
}
