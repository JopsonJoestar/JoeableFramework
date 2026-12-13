package com.joeableframework.admin.modules.rights.service;

import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ISysRoleService extends ICrudService<SysRole> {

    List<SysRole> listOrdered();

    boolean existsBySysRoleId(String sysRoleId);

    boolean existsBySysRoleCode(String sysRoleCode);

    boolean existsByParentId(String parentId);

    boolean updateEnabledById(SysRole sysRole, Boolean enabled);
}
