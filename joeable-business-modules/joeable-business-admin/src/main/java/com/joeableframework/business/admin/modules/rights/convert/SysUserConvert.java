package com.joeableframework.business.admin.modules.rights.convert;

import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserCreateParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserUpdateParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.result.SysUserDetail;
import com.joeableframework.business.admin.modules.rights.domain.dto.result.SysUserRow;
import com.joeableframework.business.admin.modules.rights.domain.entity.SysUser;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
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
    void toEntity(SysUserUpdateParam param, @MappingTarget SysUser user);

    SysUserRow toRow(SysUser user);

    SysUserDetail toDetail(SysUser user);
}
