package com.joeableframework.admin.modules.rights.convert;

import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsRow;
import com.joeableframework.admin.modules.rights.domain.entity.SysRights;
import com.joeableframework.security.principal.LoginUserDetails;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper
public interface SysRightsConvert {

    SysRightsDetail toDetail(LoginUserDetails loginUser);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "sysUserId", source = "sysUserId")
    @Mapping(target = "sysOrgId", source = "sysOrgId")
    @Mapping(target = "sysRoleId", source = "sysRoleId")
    @Mapping(target = "dataScope", source = "dataScope")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    SysRights toEntity(SysRightsCreateParam param);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "dataScope", source = "dataScope")
    void toEntity(SysRightsUpdateParam param, @MappingTarget SysRights sysRights);

    SysRightsRow toRow(SysRights sysRights, String sysOrgName, String sysRoleName, List<String> extraOrgIds);
}
