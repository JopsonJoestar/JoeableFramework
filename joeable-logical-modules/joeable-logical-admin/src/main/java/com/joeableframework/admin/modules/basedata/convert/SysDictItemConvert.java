package com.joeableframework.admin.modules.basedata.convert;

import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictItemCreateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictItemUpdateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictItemRow;
import com.joeableframework.admin.modules.basedata.domain.entity.SysDictItem;
import com.joeableframework.core.enums.IBaseEnum;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface SysDictItemConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "sysDictId", source = "sysDictId")
    @Mapping(target = "sysDictItemCode", source = "sysDictItemCode")
    @Mapping(target = "sysDictItemName", source = "sysDictItemName")
    @Mapping(target = "color", source = "color")
    @Mapping(target = "sortNo", source = "sortNo", defaultValue = "0")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    @Mapping(target = "remark", source = "remark")
    SysDictItem toEntity(SysDictItemCreateParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "sysDictItemCode", source = "sysDictItemCode")
    @Mapping(target = "sysDictItemName", source = "sysDictItemName")
    @Mapping(target = "color", source = "color")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "remark", source = "remark")
    void toEntity(SysDictItemUpdateParam param, @MappingTarget SysDictItem sysDictItem);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "sysDictId", source = "sysDictId")
    @Mapping(target = "sysDictItemCode", expression = "java(item.getCode().toString())")
    @Mapping(target = "sysDictItemName", source = "item.label")
    @Mapping(target = "color", source = "item.color")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "enabled", constant = "true")
    SysDictItem toEntity(String sysDictId, IBaseEnum<?> item, int sortNo);

    SysDictItemRow toRow(SysDictItem sysDictItem);
}
