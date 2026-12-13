package com.joeableframework.admin.modules.rights.convert;

import com.joeableframework.admin.modules.rights.domain.dto.param.SysResCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResImportNode;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResDetail;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface SysResConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "parentId", source = "parentId")
    @Mapping(target = "sysResType", source = "sysResType")
    @Mapping(target = "sysResName", source = "sysResName")
    @Mapping(target = "routeName", source = "routeName")
    @Mapping(target = "routePath", source = "routePath")
    @Mapping(target = "component", source = "component")
    @Mapping(target = "permission", source = "permission")
    @Mapping(target = "sortNo", source = "sortNo", defaultValue = "0")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    @Mapping(target = "remark", source = "remark")
    SysRes toEntity(SysResCreateParam param);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "sysResType", source = "sysResType")
    @Mapping(target = "sysResName", source = "sysResName")
    @Mapping(target = "routeName", source = "routeName")
    @Mapping(target = "routePath", source = "routePath")
    @Mapping(target = "component", source = "component")
    @Mapping(target = "permission", source = "permission")
    @Mapping(target = "sortNo", source = "sortNo", defaultValue = "0")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    @Mapping(target = "remark", source = "remark")
    SysRes toEntity(SysResImportNode param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "parentId", source = "parentId")
    @Mapping(target = "sysResName", source = "sysResName")
    @Mapping(target = "routeName", source = "routeName")
    @Mapping(target = "routePath", source = "routePath")
    @Mapping(target = "component", source = "component")
    @Mapping(target = "permission", source = "permission")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    void toEntity(SysResUpdateParam param, @MappingTarget SysRes sysRes);

    SysResDetail toDetail(SysRes sysRes, boolean granted);
}
