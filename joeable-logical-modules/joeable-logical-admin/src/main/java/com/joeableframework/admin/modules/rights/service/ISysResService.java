package com.joeableframework.admin.modules.rights.service;

import com.joeableframework.admin.modules.rights.domain.dto.result.SysResMenu;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResRow;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResTree;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.mybatisplus.service.ICrudService;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

public interface ISysResService extends ICrudService<SysRes> {

    SysResTree getTreeByRootId(String rootId);

    List<SysResRow> listSelfAndAncestorsBySysResId(String sysResId);

    List<Integer> listDuplicateRouteNameIndexes(List<String> routeNames);

    boolean existsByRootIdAndRouteName(String rootId, String routeName, @Nullable String excludeId);

    boolean existsByPermission(String permission, @Nullable String excludeId);

    boolean existsRoleAuthBySysResId(String sysResId);

    boolean existsByParentId(String parentId);

    boolean updateEnabledById(SysRes sysRes, Boolean enabled);

    List<SysResMenu> listWebsiteMenusBySysRoleId(String sysRoleId, String sysRoleCode);

    Set<String> listPermissionsBySysRoleId(String sysRoleId, String sysRoleCode);
}
