package com.joeableframework.admin.modules.rights.service;

import com.joeableframework.admin.modules.rights.domain.dto.result.SysResManageTree;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResMenu;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResRow;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResTree;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.mybatisplus.service.ICrudService;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

public interface ISysResService extends ICrudService<SysRes> {

    List<SysRes> listByRootId(String rootId);

    SysResManageTree getManageTreeByRootId(String rootId);

    SysResTree getTreeByRootId(String rootId);

    List<SysResRow> listSelfAndParentBySysResId(String sysResId);

    boolean existsByRootIdAndRouteName(String rootId, String routeName, @Nullable String excludeId);

    boolean existsByPermission(String permission, @Nullable String excludeId);

    Set<String> listExistingPermissions(Set<String> permissions);

    boolean existsBySysResId(String sysResId);

    boolean existsByParentId(String parentId);

    boolean existsByParentIdAndRoutePath(String parentId, String routePath);

    boolean updateEnabledById(SysRes sysRes, Boolean enabled);

    List<SysResMenu> listMenusByRootId(String rootId, boolean allMenus, Set<String> grantedIds);

    Set<String> listPermissionsBySysRoleId(String sysRoleId, String sysRoleCode);
}
