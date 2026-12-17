package com.joeableframework.admin.modules.rights.service;

import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.mybatisplus.service.ICrudService;
import org.jspecify.annotations.Nullable;

import java.util.List;

public interface ISysRoleService extends ICrudService<SysRole> {

    List<SysRole> listOrdered(@Nullable String codePrefix);

    /** 身份授权与回显共用，包含停用项，不读取备注和审计信息。 */
    List<SysRole> listAssignmentOptions(@Nullable String codePrefix);

    List<SysRole> listSelfAndChildren(String roleId);

    @Nullable String getMaxSysRoleCodeByParentId(String parentId);

    List<String> listActiveCodesByParentId(String parentId);

    boolean existsByParentId(String parentId);

    boolean updateEnabledById(SysRole sysRole, Boolean enabled);
}
