package com.joeableframework.ecwms.modules.basedata.convert;

import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.ExtFieldConfigRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.ExtFieldConfig;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface ExtFieldConfigConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "extScope", source = "extScope")
    @Mapping(target = "fieldName", source = "fieldName")
    @Mapping(target = "displayName", source = "displayName")
    @Mapping(target = "dataType", source = "dataType")
    @Mapping(target = "controlType", source = "controlType")
    @Mapping(target = "required", source = "required")
    @Mapping(target = "formVisible", source = "formVisible")
    @Mapping(target = "detailVisible", source = "detailVisible")
    @Mapping(target = "queryVisible", source = "queryVisible")
    @Mapping(target = "listVisible", source = "listVisible")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "enabled", constant = "true")
    @Mapping(target = "locked", constant = "false")
    ExtFieldConfig toEntity(ExtFieldConfigCreateParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "extScope", source = "extScope")
    @Mapping(target = "fieldName", source = "fieldName")
    @Mapping(target = "displayName", source = "displayName")
    @Mapping(target = "dataType", source = "dataType")
    @Mapping(target = "controlType", source = "controlType")
    @Mapping(target = "required", source = "required")
    @Mapping(target = "formVisible", source = "formVisible")
    @Mapping(target = "detailVisible", source = "detailVisible")
    @Mapping(target = "queryVisible", source = "queryVisible")
    @Mapping(target = "listVisible", source = "listVisible")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "remark", source = "remark")
    void toEntity(ExtFieldConfigUpdateParam param, @MappingTarget ExtFieldConfig entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "extFieldConfigId", source = "extFieldConfigId")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "extScope", source = "extScope")
    @Mapping(target = "fieldName", source = "fieldName")
    @Mapping(target = "displayName", source = "displayName")
    @Mapping(target = "dataType", source = "dataType")
    @Mapping(target = "controlType", source = "controlType")
    @Mapping(target = "required", source = "required")
    @Mapping(target = "formVisible", source = "formVisible")
    @Mapping(target = "detailVisible", source = "detailVisible")
    @Mapping(target = "queryVisible", source = "queryVisible")
    @Mapping(target = "listVisible", source = "listVisible")
    @Mapping(target = "locked", source = "locked")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "version", source = "version")
    @Mapping(target = "createId", source = "createId")
    @Mapping(target = "createTime", source = "createTime")
    @Mapping(target = "updateId", source = "updateId")
    @Mapping(target = "updateTime", source = "updateTime")
    ExtFieldConfigRow toRow(ExtFieldConfig entity);
}
