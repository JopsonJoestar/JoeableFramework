package com.joeableframework.admin.modules.rights.facade.impl;

import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleAuthSaveParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResNode;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResTreeOption;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRoleAuthTree;
import com.joeableframework.admin.modules.rights.domain.entity.SysRoleAuth;
import com.joeableframework.admin.modules.rights.facade.ISysRoleAuthFacade;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysRoleAuthFacade implements ISysRoleAuthFacade {

    private final ISysRoleService sysRoleService;
    private final ISysResService sysResService;
    private final ISysRoleAuthService sysRoleAuthService;

    @Override
    public List<SysResTreeOption> doListTreeOptions() {
        return Arrays.stream(SysResTreeEnum.values())
                .map(tree -> new SysResTreeOption(tree, tree.getLabel(), tree == SysResTreeEnum.SYS_RES_WEB_ROOT))
                .toList();
    }

    @Override
    public R<SysRoleAuthTree> doGetTree(String sysRoleId, SysResTreeEnum treeCode) {
        LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
        var sysRole = sysRoleService.getOptById(sysRoleId).orElse(null);
        if (sysRole == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        if (!loginUser.getSysRoleId().equals(sysRole.getParentId())) {
            throw new AccessDeniedException("只能向直接下级角色授权");
        }
        boolean admin = SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode());
        Set<String> owned = admin ? Set.of() : sysRoleAuthService.listBySysRoleId(loginUser.getSysRoleId()).stream()
                .map(SysRoleAuth::getSysResId).collect(Collectors.toSet());
        Set<String> assigned = sysRoleAuthService.listBySysRoleId(sysRoleId).stream()
                .map(SysRoleAuth::getSysResId).collect(Collectors.toSet());
        var tree = sysResService.getTreeByRootId(treeCode.getId());
        var result = new SysRoleAuthTree(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (SysResNode node : tree.getChildren()) {
            if (includeResource(node, true, admin, owned, assigned, result)) {
                result.getChildren().add(node);
            }
        }
        return R.ok(result);
    }

    // 停用资源只保留已有授权供撤回，父目录仅用于定位。
    private boolean includeResource(SysResNode node, boolean parentEnabled, boolean admin, Set<String> owned,
                                    Set<String> assigned, SysRoleAuthTree result) {
        boolean enabled = parentEnabled && Boolean.TRUE.equals(node.getEnabled());
        node.getChildren().removeIf(child -> !includeResource(child, enabled, admin, owned, assigned, result));
        String id = node.getSysResId();
        boolean selectable = enabled && (admin || owned.contains(id))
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
        String sysRoleId = param.getSysRoleId();
        var loaded = doGetTree(sysRoleId, param.getTreeCode());
        if (loaded.getData() == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        var tree = loaded.getData();
        Set<String> add = new HashSet<>(param.getSysResIds());
        add.removeAll(tree.getGrantedIds());
        if (!new HashSet<>(tree.getSelectableIds()).containsAll(add)) {
            throw new AccessDeniedException("存在不可授予的资源");
        }
        Set<String> remove = new HashSet<>(tree.getGrantedIds());
        remove.removeAll(param.getSysResIds());
        for (String sysResId : remove) {
            if (sysRoleAuthService.existsByParentRoleIdAndSysResId(sysRoleId, sysResId)) {
                return R.fail(ResultCode.RELATED_DATA_EXISTS, "请先撤回下级角色的对应授权");
            }
        }
        for (SysRoleAuth sysRoleAuth : sysRoleAuthService.listBySysRoleId(sysRoleId)) {
            if (remove.contains(sysRoleAuth.getSysResId()) && !sysRoleAuthService.deleteById(sysRoleAuth.getSysRoleAuthId())) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "撤回角色授权失败");
            }
        }
        for (String sysResId : add) {
            var sysRoleAuth = new SysRoleAuth();
            sysRoleAuth.setSysRoleId(sysRoleId);
            sysRoleAuth.setSysResId(sysResId);
            if (!sysRoleAuthService.save(sysRoleAuth)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "保存角色授权失败");
            }
        }
        return R.ok();
    }
}
