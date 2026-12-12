package com.joeableframework.admin.modules.rights.service;

import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Set;

public interface ISysResService extends ICrudService<SysRes> {

    Set<String> listPermissionsBySysRoleId(String sysRoleId, String sysRoleCode);
}
