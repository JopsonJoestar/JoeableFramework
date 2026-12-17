package com.joeableframework.admin.modules.rights.service;

import com.joeableframework.admin.modules.rights.domain.entity.SysRoleAuth;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface ISysRoleAuthService extends ICrudService<SysRoleAuth> {

    List<SysRoleAuth> listBySysRoleId(String sysRoleId);

    Set<String> listSysResIdsBySysRoleId(String sysRoleId);

    boolean existsBySysResId(String sysResId);

    boolean existsBySysRoleId(String sysRoleId);

    boolean existsByParentRoleCodeAndSysResIds(String parentRoleCode, Collection<String> sysResIds);
}
