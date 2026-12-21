package com.joeableframework.admin.modules.rights.facade.impl;

import com.joeableframework.admin.common.enums.AdminUniqueKeyEnum;
import com.joeableframework.admin.common.enums.SysOrgTypeEnum;
import com.joeableframework.admin.modules.rights.authorization.SysOrgScope;
import com.joeableframework.admin.modules.rights.convert.AdminNameContext;
import com.joeableframework.admin.modules.rights.convert.SysOrgConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysOrgRow;
import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.admin.modules.rights.facade.ISysOrgFacade;
import com.joeableframework.admin.modules.rights.hierarchy.HierarchyCodeAllocator;
import com.joeableframework.admin.modules.rights.organization.SysOrgReference;
import com.joeableframework.admin.modules.rights.service.ISysOrgService;
import com.joeableframework.admin.modules.rights.service.ISysRightsExtraService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.datascope.authorization.SysOrgCodePath;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SysOrgFacade implements ISysOrgFacade {

    private final ISysOrgService sysOrgService;
    private final SysOrgConvert sysOrgConvert;
    private final ISysRightsService sysRightsService;
    private final ISysRightsExtraService sysRightsExtraService;
    private final List<SysOrgReference> sysOrgReferences;

    @Override
    public R<List<SysOrgRow>> doGetTree() {
        var loginUser = SecurityUtil.requireLoginUser();
        var scope = SysOrgScope.of(loginUser);
        var rows = sysOrgService.listOrdered(scope.isAdministrator() ? null : loginUser.getSysOrgCode()).stream()
                .filter(row -> scope.isAdministrator() || scope.contains(row.getSysOrgCode()))
                .map(sysOrgConvert::toRow).toList();
        AdminNameContext.resolveTreeIds(rows, SysOrgRow::getSysOrgId, SysOrgRow::getParentId, SysOrgRow::setParentId);
        return R.ok(rows);
    }

    @Override
    public R<SysOrgRow> doGetById(String sysOrgId) {
        var scope = SysOrgScope.of(SecurityUtil.requireLoginUser());
        var sysOrg = sysOrgService.getOptById(sysOrgId).orElse(null);
        if (sysOrg == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        scope.requireAccess(sysOrg, false);
        return R.ok(sysOrgConvert.toRow(sysOrg));
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doCreate(SysOrgCreateParam param) {
        var scope = SysOrgScope.of(SecurityUtil.requireLoginUser());
        var parent = sysOrgService.getOptById(param.getParentId()).orElse(null);
        if (parent == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        scope.requireAccess(parent, false);
        String parentId = parent.getSysOrgId();
        String parentCode = parent.getSysOrgCode();
        if (!HierarchyCodeAllocator.isValid(parentCode)) {
            return R.fail(ResultCode.DATA_INCONSISTENT, "上级组织编码异常");
        }
        if (parent.getSysOrgType() == SysOrgTypeEnum.DEPARTMENT && param.getSysOrgType() != SysOrgTypeEnum.DEPARTMENT) {
            return R.fail(ResultCode.INVALID_HIERARCHY, "部门下只能新增部门");
        }
        if (parentCode.length() == SysOrgCodePath.SEGMENT_LENGTH * SysOrgCodePath.MAX_DEPTH) {
            return R.fail(ResultCode.HIERARCHY_DEPTH_EXCEEDED, "组织层级已达上限");
        }
        int next = HierarchyCodeAllocator.nextSequence(parentCode, sysOrgService.getMaxSysOrgCodeByParentId(parentId),
                () -> sysOrgService.listActiveCodesByParentId(parentId));
        if (next == 0) {
            return R.fail(ResultCode.DATA_INCONSISTENT, "同级组织编码异常");
        }
        if (next > SysOrgCodePath.MAX_SEQUENCE) {
            return R.fail(ResultCode.SEQUENCE_EXHAUSTED, "同级组织编码已用尽");
        }
        SysOrg sysOrg = sysOrgConvert.toEntity(param);
        sysOrg.setParentId(parentId);
        sysOrg.setSysOrgCode(HierarchyCodeAllocator.childCode(parentCode, next));
        return AdminUniqueKeyEnum.ORG_CODE.write(() -> sysOrgService.save(sysOrg))
                ? R.ok(sysOrg.getSysOrgId()) : R.fail(ResultCode.DATA_WRITE_FAILED);
    }

    @Override
    @Transactional
    public R<String> doUpdateById(SysOrgUpdateParam param) {
        var scope = SysOrgScope.of(SecurityUtil.requireLoginUser());
        var sysOrg = sysOrgService.getOptById(param.getSysOrgId()).orElse(null);
        if (sysOrg == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        scope.requireAccess(sysOrg, false);
        sysOrgConvert.toEntity(param, sysOrg);
        return sysOrgService.updateById(sysOrg) ? R.ok(sysOrg.getSysOrgId()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Boolean> doEnabledById(SysOrgEnabledParam param) {
        var scope = SysOrgScope.of(SecurityUtil.requireLoginUser());
        var sysOrg = sysOrgService.getOptById(param.getSysOrgId()).orElse(null);
        if (sysOrg == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        scope.requireAccess(sysOrg, true);
        if (!sysOrgService.updateEnabledById(sysOrg, param.getEnabled())) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        if (!param.getEnabled()) {
            sysRightsExtraService.deleteBySysOrgId(sysOrg.getSysOrgId());
        }
        return R.ok(param.getEnabled());
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Void> doDeleteById(String sysOrgId) {
        var scope = SysOrgScope.of(SecurityUtil.requireLoginUser());
        var sysOrg = sysOrgService.getOptById(sysOrgId).orElse(null);
        if (sysOrg == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        scope.requireAccess(sysOrg, true);
        sysOrgId = sysOrg.getSysOrgId();
        if (sysOrgService.existsByParentId(sysOrgId) || sysRightsService.existsBySysOrgId(sysOrgId)
                || sysRightsExtraService.existsBySysOrgId(sysOrgId)) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "请先处理下级组织、关联身份和额外组织");
        }
        if (sysOrgReferences.stream().anyMatch(reference ->
                reference.existsByOrganization(sysOrg.getSysOrgId(), sysOrg.getSysOrgCode()))) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "该组织已被业务资料引用");
        }
        return sysOrgService.deleteById(sysOrgId) ? R.ok() : R.fail(ResultCode.RESOURCE_NOT_FOUND);
    }
}
