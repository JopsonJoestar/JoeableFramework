package com.joeableframework.admin.modules.rights.service;

import com.joeableframework.admin.modules.rights.domain.entity.SysRoleAuth;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ISysRoleAuthService extends ICrudService<SysRoleAuth> {

    List<SysRoleAuth> listBySysRoleId(String sysRoleId);

    boolean existsBySysRoleId(String sysRoleId);

    boolean existsByParentRoleIdAndSysResId(String parentRoleId, String sysResId);
}
