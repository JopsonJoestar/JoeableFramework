package com.joeableframework.admin.modules.basedata.convert;

import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictCreateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictUpdateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictRow;
import com.joeableframework.admin.modules.basedata.domain.entity.SysDict;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface SysDictConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "fixed", constant = "false")
    @Mapping(target = "sysDictCode", source = "sysDictCode")
    @Mapping(target = "sysDictName", source = "sysDictName")
    @Mapping(target = "sortNo", source = "sortNo", defaultValue = "0")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    @Mapping(target = "remark", source = "remark")
    SysDict toEntity(SysDictCreateParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "sysDictName", source = "sysDictName")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "remark", source = "remark")
    void toEntity(SysDictUpdateParam param, @MappingTarget SysDict sysDict);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "sysDictCode", source = "code")
    @Mapping(target = "sysDictName", source = "label")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "fixed", constant = "true")
    @Mapping(target = "enabled", constant = "true")
    SysDict toEntity(String code, String label, int sortNo);

    SysDictRow toRow(SysDict sysDict);
}
