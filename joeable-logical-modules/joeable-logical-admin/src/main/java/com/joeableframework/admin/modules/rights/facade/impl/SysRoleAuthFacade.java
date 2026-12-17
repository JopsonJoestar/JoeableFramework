package com.joeableframework.admin.modules.rights.facade.impl;

import com.joeableframework.admin.modules.rights.authorization.SysUserManagementPolicy;
import com.joeableframework.admin.common.enums.AdminUniqueKeyEnum;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleAuthSaveParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResNode;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResTreeOption;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRoleAuthTree;
import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.admin.modules.rights.domain.entity.SysRoleAuth;
import com.joeableframework.admin.modules.rights.facade.ISysRoleAuthFacade;
import com.joeableframework.admin.modules.rights.hierarchy.HierarchyCodeAllocator;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.service.ISysRoleAuthService;
import com.joeableframework.admin.modules.rights.service.ISysRoleService;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.security.constant.SecurityConstant;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
@RequiredArgsConstructor
public class SysRoleAuthFacade implements ISysRoleAuthFacade {

    private final ISysRoleService sysRoleService;
    private final ISysResService sysResService;
    private final ISysRoleAuthService sysRoleAuthService;

    @Override
    public List<SysResTreeOption> doListTreeOptions() {
        return Arrays.stream(SysResTreeEnum.values())
                .map(tree -> new SysResTreeOption(tree, tree.getLabel(), tree == SysResTreeEnum.SYS_RES_WEB_TREE))
                .toList();
    }

    @Override
    public R<SysRoleAuthTree> doGetTree(String sysRoleId, SysResTreeEnum treeCode) {
        LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
        var sysRole = loadTargetRole(sysRoleId, loginUser);
        if (sysRole == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        var grants = sysRoleAuthService.listBySysRoleId(sysRole.getSysRoleId());
        return R.ok(buildTree(treeCode, loginUser, grants));
    }

    private @Nullable SysRole loadTargetRole(String sysRoleId, LoginUserDetails loginUser) {
        if (!HierarchyCodeAllocator.isValid(loginUser.getSysRoleCode())) {
            throw new AccessDeniedException("当前角色编码异常");
        }
        var sysRole = sysRoleService.getOptById(sysRoleId).orElse(null);
        if (sysRole != null && !loginUser.getSysRoleId().equalsIgnoreCase(sysRole.getParentId())) {
            throw new AccessDeniedException("只能向直接下级角色授权");
        }
        return sysRole;
    }

    private SysRoleAuthTree buildTree(SysResTreeEnum treeCode, LoginUserDetails loginUser, List<SysRoleAuth> grants) {
        boolean admin = SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode());
        Set<String> owned = admin ? Set.of() : sysRoleAuthService.listSysResIdsBySysRoleId(loginUser.getSysRoleId());
        var assigned = new TreeSet<String>(Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER));
        grants.forEach(auth -> assigned.add(auth.getSysResId()));
        var tree = sysResService.getTreeByRootId(treeCode.getId());
        var result = new SysRoleAuthTree(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (SysResNode node : tree.getChildren()) {
            if (includeResource(node, true, admin, owned, assigned, result)) {
                result.getChildren().add(node);
            }
        }
        return result;
    }

    // 停用资源只保留已有授权供撤回，父目录仅用于定位。
    private boolean includeResource(SysResNode node, boolean parentEnabled, boolean admin, Set<String> owned,
                                    Set<String> assigned, SysRoleAuthTree result) {
        boolean enabled = parentEnabled && Boolean.TRUE.equals(node.getEnabled());
        node.getChildren().removeIf(child -> !includeResource(child, enabled, admin, owned, assigned, result));
        String id = node.getSysResId();
        boolean selectable = enabled && (admin || owned.contains(id)
                && !SysUserManagementPolicy.MANAGE_ALL.equals(node.getPermission()))
                && (node.getSysResType() == SysResTypeEnum.MENU || node.getSysResType() == SysResTypeEnum.BUTTON);
        if (selectable) {
            result.getSelectableIds().add(id);
        }
        if (assigned.contains(id)) {
            result.getGrantedIds().add(id);
        }
        return selectable || assigned.contains(id) || !node.getChildren().isEmpty();
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Void> doSave(SysRoleAuthSaveParam param) {
        LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
        var sysRole = loadTargetRole(param.getSysRoleId(), loginUser);
        if (sysRole == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        String roleCode = sysRole.getSysRoleCode();
        if (!HierarchyCodeAllocator.isDirectChild(loginUser.getSysRoleCode(), roleCode)) {
            return R.fail(ResultCode.DATA_INCONSISTENT, "被授权角色编码异常");
        }
        String sysRoleId = sysRole.getSysRoleId();
        var grants = sysRoleAuthService.listBySysRoleId(sysRoleId);
        var tree = buildTree(param.getTreeCode(), loginUser, grants);
        // 请求必须精确匹配树上的主键。仅回查历史关联时忽略大小写。
        var unmatched = new HashSet<>(param.getSysResIds());
        var remove = new TreeSet<String>(Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER));
        for (String id : tree.getGrantedIds()) {
            if (!unmatched.remove(id)) {
                remove.add(id);
            }
        }
        var add = new ArrayList<String>();
        for (String id : tree.getSelectableIds()) {
            if (unmatched.remove(id)) {
                add.add(id);
            }
        }
        if (!unmatched.isEmpty()) {
            throw new AccessDeniedException("存在不可授予的资源");
        }
        if (!remove.isEmpty() && sysRoleAuthService.existsByParentRoleCodeAndSysResIds(roleCode, remove)) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "请先撤回下级角色的对应授权");
        }
        for (SysRoleAuth sysRoleAuth : grants) {
            if (remove.contains(sysRoleAuth.getSysResId()) && !sysRoleAuthService.deleteById(sysRoleAuth.getSysRoleAuthId())) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "撤回角色授权失败");
            }
        }
        for (String sysResId : add) {
            var sysRoleAuth = new SysRoleAuth();
            sysRoleAuth.setSysRoleId(sysRoleId);
            sysRoleAuth.setSysRoleCode(roleCode);
            sysRoleAuth.setSysResId(sysResId);
            if (!AdminUniqueKeyEnum.ROLE_AUTH.write(() -> sysRoleAuthService.save(sysRoleAuth))) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "保存角色授权失败");
            }
        }
        return R.ok();
    }
}
