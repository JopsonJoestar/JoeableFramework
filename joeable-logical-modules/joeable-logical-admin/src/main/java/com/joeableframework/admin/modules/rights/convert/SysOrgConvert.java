package com.joeableframework.admin.modules.rights.convert;

import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysOrgRow;
import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface SysOrgConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "parentId", source = "parentId")
    @Mapping(target = "sysOrgType", source = "sysOrgType")
    @Mapping(target = "sysOrgName", source = "sysOrgName")
    @Mapping(target = "sortNo", source = "sortNo", defaultValue = "0")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    @Mapping(target = "remark", source = "remark")
    SysOrg toEntity(SysOrgCreateParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "sysOrgName", source = "sysOrgName")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "remark", source = "remark")
    void toEntity(SysOrgUpdateParam param, @MappingTarget SysOrg sysOrg);

    SysOrgRow toRow(SysOrg sysOrg);
}
