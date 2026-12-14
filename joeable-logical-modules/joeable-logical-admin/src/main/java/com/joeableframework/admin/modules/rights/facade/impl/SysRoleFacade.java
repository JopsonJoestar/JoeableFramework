package com.joeableframework.admin.modules.rights.facade.impl;

import com.joeableframework.admin.modules.rights.convert.SysRoleConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRoleRow;
import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.admin.modules.rights.domain.entity.SysRoleAuth;
import com.joeableframework.admin.modules.rights.facade.ISysRoleFacade;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.ISysRoleAuthService;
import com.joeableframework.admin.modules.rights.service.ISysRoleService;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.security.constant.SecurityConstant;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysRoleFacade implements ISysRoleFacade {

    private final ISysRoleService sysRoleService;
    private final SysRoleConvert sysRoleConvert;
    private final ISysRightsService sysRightsService;
    private final ISysRoleAuthService sysRoleAuthService;

    @Override
    public R<List<SysRoleRow>> doGetTree() {
        LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
        boolean admin = SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode());
        return R.ok(sysRoleService.listOrdered().stream()
                .filter(row -> admin || loginUser.getSysRoleId().equals(row.getParentId())
                        || loginUser.getSysRoleId().equals(row.getSysRoleId()))
                .map(sysRoleConvert::toRow).toList());
    }

    @Override
    public R<SysRoleRow> doGetById(String sysRoleId) {
        var sysRole = sysRoleService.getOptById(sysRoleId).orElse(null);
        if (sysRole == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        requireRoleManagementAccess(sysRole, false);
        return R.ok(sysRoleConvert.toRow(sysRole));
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doCreate(SysRoleCreateParam param) {
        LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
        String parentId = param.getParentId();
        boolean admin = SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode());
        if (!admin && !loginUser.getSysRoleId().equals(parentId)) {
            throw new AccessDeniedException("只能新增直接下级角色");
        }
        if (!sysRoleService.existsBySysRoleId(parentId)) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        if (SecurityConstant.ADMINISTRATOR.equalsIgnoreCase(param.getSysRoleCode())
                || sysRoleService.existsBySysRoleCode(param.getSysRoleCode())) {
            return R.fail(ResultCode.DUPLICATE_RECORD, "角色编码已使用");
        }
        SysRole sysRole = sysRoleConvert.toEntity(param);
        return sysRoleService.save(sysRole) ? R.ok(sysRole.getSysRoleId()) : R.fail(ResultCode.DATA_WRITE_FAILED);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doUpdateById(SysRoleUpdateParam param) {
        var sysRole = sysRoleService.getOptById(param.getSysRoleId()).orElse(null);
        if (sysRole == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        requireRoleManagementAccess(sysRole, true);
        if (!Objects.equals(sysRole.getParentId(), param.getParentId())) {
            LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
            if (!SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode())) {
                throw new AccessDeniedException("仅超级管理员可调整上级角色");
            }
            var rolesById = sysRoleService.listOrdered().stream().collect(Collectors.toMap(SysRole::getSysRoleId, role -> role));
            var visited = new HashSet<String>();
            visited.add(sysRole.getSysRoleId());
            String parentId = param.getParentId();
            while (parentId != null) {
                SysRole parentRole = rolesById.get(parentId);
                if (parentRole == null) {
                    return R.fail(ResultCode.RESOURCE_NOT_FOUND, "上级角色不存在");
                }
                if (!visited.add(parentId)) {
                    return R.fail(ResultCode.HIERARCHY_CYCLE, "角色层级不能形成循环");
                }
                parentId = parentRole.getParentId();
            }
            if (!SecurityConstant.ADMINISTRATOR.equals(rolesById.get(param.getParentId()).getSysRoleCode())) {
                var allowed = sysRoleAuthService.listBySysRoleId(param.getParentId()).stream()
                        .map(SysRoleAuth::getSysResId).collect(Collectors.toSet());
                if (sysRoleAuthService.listBySysRoleId(sysRole.getSysRoleId()).stream().anyMatch(g -> !allowed.contains(g.getSysResId()))) {
                    return R.fail(ResultCode.BUSINESS_RULE_VIOLATION, "新上级未覆盖原有授权");
                }
            }
        }
        sysRoleConvert.toEntity(param, sysRole);
        return sysRoleService.updateById(sysRole) ? R.ok(sysRole.getSysRoleId()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(SysRoleEnabledParam param) {
        var sysRole = sysRoleService.getOptById(param.getSysRoleId()).orElse(null);
        if (sysRole == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        requireRoleManagementAccess(sysRole, true);
        return sysRoleService.updateEnabledById(sysRole, param.getEnabled())
                ? R.ok(param.getEnabled()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Void> doDeleteById(String sysRoleId) {
        var sysRole = sysRoleService.getOptById(sysRoleId).orElse(null);
        if (sysRole == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        requireRoleManagementAccess(sysRole, true);
        if (sysRoleService.existsByParentId(sysRoleId) || sysRightsService.existsBySysRoleId(sysRoleId)
                || sysRoleAuthService.existsBySysRoleId(sysRoleId)) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "请先处理下级角色、关联身份和角色授权");
        }
        return sysRoleService.deleteById(sysRoleId) ? R.ok() : R.fail(ResultCode.RESOURCE_NOT_FOUND);
    }

    private void requireRoleManagementAccess(SysRole sysRole, boolean writing) {
        LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
        if (writing && SecurityConstant.ADMINISTRATOR.equals(sysRole.getSysRoleCode())) {
            throw new AccessDeniedException("内置根角色受保护");
        }
        if (!SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode())
                && !loginUser.getSysRoleId().equals(sysRole.getParentId())
                && (writing || !loginUser.getSysRoleId().equals(sysRole.getSysRoleId()))) {
            throw new AccessDeniedException("只能维护直接下级角色");
        }
    }
}
