package com.joeableframework.admin.modules.rights.facade.impl;

import com.joeableframework.admin.modules.rights.authorization.SysRoleScope;
import com.joeableframework.admin.common.enums.AdminUniqueKeyEnum;
import com.joeableframework.admin.modules.rights.convert.AdminNameContext;
import com.joeableframework.admin.modules.rights.convert.SysRoleConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRoleUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRoleRow;
import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.admin.modules.rights.facade.ISysRoleFacade;
import com.joeableframework.admin.modules.rights.hierarchy.HierarchyCodeAllocator;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.ISysRoleAuthService;
import com.joeableframework.admin.modules.rights.service.ISysRoleService;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.datascope.authorization.SysOrgCodePath;
import com.joeableframework.security.constant.SecurityConstant;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SysRoleFacade implements ISysRoleFacade {

    private final ISysRoleService sysRoleService;
    private final SysRoleConvert sysRoleConvert;
    private final ISysRightsService sysRightsService;
    private final ISysRoleAuthService sysRoleAuthService;

    @Override
    public R<List<SysRoleRow>> doGetTree() {
        var loginUser = SecurityUtil.requireLoginUser();
        var scope = SysRoleScope.of(loginUser);
        var roles = scope.isAdministrator() ? sysRoleService.listOrdered(null)
                : sysRoleService.listSelfAndChildren(loginUser.getSysRoleId());
        var rows = roles.stream()
                .filter(row -> scope.isAdministrator() || scope.isDirectChild(row)
                        || loginUser.getSysRoleId().equalsIgnoreCase(row.getSysRoleId()))
                .map(sysRoleConvert::toRow).toList();
        AdminNameContext.resolveTreeIds(rows, SysRoleRow::getSysRoleId, SysRoleRow::getParentId, SysRoleRow::setParentId);
        return R.ok(rows);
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
        var loginUser = SecurityUtil.requireLoginUser();
        String parentId = param.getParentId();
        boolean admin = SysRoleScope.of(loginUser).isAdministrator();
        if (!admin && !loginUser.getSysRoleId().equalsIgnoreCase(parentId)) {
            throw new AccessDeniedException("只能新增直接下级角色");
        }
        var parentRole = sysRoleService.getOptById(parentId).orElse(null);
        if (parentRole == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        String parentCode = parentRole.getSysRoleCode();
        if (!HierarchyCodeAllocator.isValid(parentCode)) {
            return R.fail(ResultCode.DATA_INCONSISTENT, "上级角色编码异常");
        }
        if (parentCode.length() == SysOrgCodePath.SEGMENT_LENGTH * SysOrgCodePath.MAX_DEPTH) {
            return R.fail(ResultCode.HIERARCHY_DEPTH_EXCEEDED, "角色层级已达上限");
        }
        String storedParentId = parentRole.getSysRoleId();
        int next = HierarchyCodeAllocator.nextSequence(parentCode, sysRoleService.getMaxSysRoleCodeByParentId(storedParentId),
                () -> sysRoleService.listActiveCodesByParentId(storedParentId));
        if (next == 0) {
            return R.fail(ResultCode.DATA_INCONSISTENT, "同级角色编码异常");
        }
        if (next > SysOrgCodePath.MAX_SEQUENCE) {
            return R.fail(ResultCode.SEQUENCE_EXHAUSTED, "同级角色编码已用尽");
        }
        SysRole sysRole = sysRoleConvert.toEntity(param);
        sysRole.setParentId(storedParentId);
        sysRole.setSysRoleCode(HierarchyCodeAllocator.childCode(parentCode, next));
        return AdminUniqueKeyEnum.ROLE_CODE.write(() -> sysRoleService.save(sysRole))
                ? R.ok(sysRole.getSysRoleId()) : R.fail(ResultCode.DATA_WRITE_FAILED);
    }

    @Override
    @Transactional
    public R<String> doUpdateById(SysRoleUpdateParam param) {
        var sysRole = sysRoleService.getOptById(param.getSysRoleId()).orElse(null);
        if (sysRole == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        requireRoleManagementAccess(sysRole, true);
        if (param.getParentId() != null && !param.getParentId().equalsIgnoreCase(sysRole.getParentId())) {
            return R.fail(ResultCode.BUSINESS_RULE_VIOLATION, "角色创建后不允许修改上级角色");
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
        sysRoleId = sysRole.getSysRoleId();
        if (sysRoleService.existsByParentId(sysRoleId) || sysRightsService.existsBySysRoleId(sysRoleId)
                || sysRoleAuthService.existsBySysRoleId(sysRoleId)) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "请先处理下级角色、关联身份和角色授权");
        }
        return sysRoleService.deleteById(sysRoleId) ? R.ok() : R.fail(ResultCode.RESOURCE_NOT_FOUND);
    }

    private void requireRoleManagementAccess(SysRole sysRole, boolean writing) {
        var loginUser = SecurityUtil.requireLoginUser();
        if (writing && SecurityConstant.ADMINISTRATOR.equals(sysRole.getSysRoleCode())) {
            throw new AccessDeniedException("内置根角色受保护");
        }
        var scope = SysRoleScope.of(loginUser);
        if (!scope.isAdministrator() && !scope.isDirectChild(sysRole)
                && (writing || !loginUser.getSysRoleId().equalsIgnoreCase(sysRole.getSysRoleId()))) {
            throw new AccessDeniedException("只能维护直接下级角色");
        }
    }
}
