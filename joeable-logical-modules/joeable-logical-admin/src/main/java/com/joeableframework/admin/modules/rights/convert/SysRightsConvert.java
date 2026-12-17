package com.joeableframework.admin.modules.rights.convert;

import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsRow;
import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.admin.modules.rights.domain.entity.SysRights;
import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.security.principal.LoginUserDetails;
import org.jspecify.annotations.Nullable;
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

    @Mapping(target = "sysOrgId", source = "sysRights.sysOrgId")
    @Mapping(target = "sysRoleId", source = "sysRights.sysRoleId")
    @Mapping(target = "enabled", source = "sysRights.enabled")
    @Mapping(target = "sysOrgName", source = "org.sysOrgName")
    @Mapping(target = "sysRoleName", source = "role.sysRoleName")
    @Mapping(target = "manageable", ignore = true)
    @Mapping(target = "readOnlyReason", ignore = true)
    SysRightsRow toRow(SysRights sysRights, List<String> extraOrgIds, @Nullable SysOrg org, @Nullable SysRole role);
}
