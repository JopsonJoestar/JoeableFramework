package com.joeableframework.admin.modules.rights.convert;

import com.joeableframework.admin.modules.rights.convert.qualifier.SysUserName;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysUserDetail;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysUserDisplay;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysUserRow;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import org.mapstruct.BeanMapping;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(uses = AdminQualifier.class)
public interface SysUserConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "sysUserCode", source = "sysUserCode")
    @Mapping(target = "sysUserName", source = "sysUserName")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    @Mapping(target = "loginFailCount", constant = "0")
    @Mapping(target = "sysUserMobile", source = "sysUserMobile")
    @Mapping(target = "sysUserEmail", source = "sysUserEmail")
    @Mapping(target = "remark", source = "remark")
    SysUser toEntity(SysUserCreateParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "sysUserName", source = "sysUserName")
    @Mapping(target = "sysUserMobile", source = "sysUserMobile")
    @Mapping(target = "sysUserEmail", source = "sysUserEmail")
    @Mapping(target = "remark", source = "remark")
    void toEntity(SysUserUpdateParam param, @MappingTarget SysUser sysUser);

    @Mapping(target = "createName", source = "createId", qualifiedBy = SysUserName.class)
    @Mapping(target = "updateName", source = "updateId", qualifiedBy = SysUserName.class)
    SysUserRow toRow(SysUser sysUser, @Context AdminNameContext context);

    List<SysUserRow> toRows(List<SysUser> users, @Context AdminNameContext context);

    SysUserDisplay toDisplay(SysUser sysUser);

    @Mapping(target = "createName", source = "createId", qualifiedBy = SysUserName.class)
    @Mapping(target = "updateName", source = "updateId", qualifiedBy = SysUserName.class)
    SysUserDetail toDetail(SysUser sysUser, @Context AdminNameContext context);
}
