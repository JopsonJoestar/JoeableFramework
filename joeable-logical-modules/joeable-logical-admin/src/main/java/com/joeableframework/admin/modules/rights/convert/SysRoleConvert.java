package com.joeableframework.admin.modules.rights.convert;

import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRoleRow;
import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface SysRoleConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "sysRoleCode", source = "sysRoleCode")
    @Mapping(target = "sysRoleName", source = "sysRoleName")
    @Mapping(target = "parentId", source = "parentId")
    @Mapping(target = "sortNo", source = "sortNo", defaultValue = "0")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    @Mapping(target = "remark", source = "remark")
    SysRole toEntity(SysRoleCreateParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "sysRoleName", source = "sysRoleName")
    @Mapping(target = "parentId", source = "parentId")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "remark", source = "remark")
    void toEntity(SysRoleUpdateParam param, @MappingTarget SysRole sysRole);

    SysRoleRow toRow(SysRole sysRole);
}
