package com.joeableframework.admin.modules.system.convert;

import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.system.domain.dto.result.ProfileDetail;
import org.mapstruct.Mapper;

@Mapper
public interface ProfileConvert {

    ProfileDetail toProfileDetail(SysUser sysUser);
}
