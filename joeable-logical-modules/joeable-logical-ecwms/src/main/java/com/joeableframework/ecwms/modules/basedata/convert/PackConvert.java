package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.PackRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface PackConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "packName", source = "packName")
    @Mapping(target = "mainUnit", source = "mainUnit")
    @Mapping(target = "innerQty", source = "innerQty")
    @Mapping(target = "innerUnit", source = "innerUnit")
    @Mapping(target = "outerQty", source = "outerQty")
    @Mapping(target = "outerUnit", source = "outerUnit")
    @Mapping(target = "palletQty", source = "palletQty")
    @Mapping(target = "palletUnit", source = "palletUnit")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "enabled", constant = "true")
    Pack toEntity(PackCreateParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "packName", source = "packName")
    @Mapping(target = "mainUnit", source = "mainUnit")
    @Mapping(target = "innerQty", source = "innerQty")
    @Mapping(target = "innerUnit", source = "innerUnit")
    @Mapping(target = "outerQty", source = "outerQty")
    @Mapping(target = "outerUnit", source = "outerUnit")
    @Mapping(target = "palletQty", source = "palletQty")
    @Mapping(target = "palletUnit", source = "palletUnit")
    @Mapping(target = "remark", source = "remark")
    void toEntity(PackUpdateParam param, @MappingTarget Pack entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "packId", source = "packId")
    @Mapping(target = "packName", source = "packName")
    @Mapping(target = "mainUnit", source = "mainUnit")
    @Mapping(target = "innerQty", source = "innerQty")
    @Mapping(target = "innerUnit", source = "innerUnit")
    @Mapping(target = "outerQty", source = "outerQty")
    @Mapping(target = "outerUnit", source = "outerUnit")
    @Mapping(target = "palletQty", source = "palletQty")
    @Mapping(target = "palletUnit", source = "palletUnit")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "version", source = "version")
    @Mapping(target = "createId", source = "createId")
    @Mapping(target = "createTime", source = "createTime")
    @Mapping(target = "updateId", source = "updateId")
    @Mapping(target = "updateTime", source = "updateTime")
    PackRow toRow(Pack entity);
}
