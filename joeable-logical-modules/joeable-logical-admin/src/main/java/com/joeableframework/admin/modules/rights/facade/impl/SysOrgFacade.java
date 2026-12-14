package com.joeableframework.admin.modules.rights.facade.impl;

import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.common.enums.SysOrgTypeEnum;
import com.joeableframework.admin.modules.rights.convert.SysOrgConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysOrgUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysOrgRow;
import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.admin.modules.rights.facade.ISysOrgFacade;
import com.joeableframework.admin.modules.rights.service.ISysOrgService;
import com.joeableframework.admin.modules.rights.service.ISysRightsExtraService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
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

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class SysOrgFacade implements ISysOrgFacade {

    private final ISysOrgService sysOrgService;
    private final SysOrgConvert sysOrgConvert;
    private final ISysRightsService sysRightsService;
    private final ISysRightsExtraService sysRightsExtraService;

    @Override
    public R<List<SysOrgRow>> doGetTree() {
        LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
        boolean admin = SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode());
        return R.ok(sysOrgService.listOrdered().stream()
                .filter(row -> admin || row.getSysOrgCode() != null && row.getSysOrgCode().startsWith(loginUser.getSysOrgCode()))
                .map(sysOrgConvert::toRow).toList());
    }

    @Override
    public R<List<SysOrgRow>> doListOptions() {
        var rows = doGetTree();
        rows.getData().forEach(row -> row.setRemark(null));
        return rows;
    }

    @Override
    public R<SysOrgRow> doGetById(String sysOrgId) {
        var sysOrg = sysOrgService.getOptById(sysOrgId).orElse(null);
        if (sysOrg == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        requireOrgManagementAccess(sysOrg, false);
        return R.ok(sysOrgConvert.toRow(sysOrg));
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doCreate(SysOrgCreateParam param) {
        LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
        String parentId = param.getParentId();
        boolean admin = SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode());
        String parentOrgCode = "";
        if (parentId == null) {
            if (!admin) {
                throw new AccessDeniedException("仅超级管理员可新增根公司");
            }
            if (param.getSysOrgType() != SysOrgTypeEnum.COMPANY) {
                return R.fail(ResultCode.INVALID_HIERARCHY, "根组织必须是公司");
            }
        } else {
            var parentOrg = sysOrgService.getOptById(parentId).orElse(null);
            if (parentOrg == null) {
                return R.fail(ResultCode.RESOURCE_NOT_FOUND);
            }
            requireOrgManagementAccess(parentOrg, false);
            if (parentOrg.getSysOrgType() == SysOrgTypeEnum.DEPARTMENT && param.getSysOrgType() != SysOrgTypeEnum.DEPARTMENT) {
                return R.fail(ResultCode.INVALID_HIERARCHY, "部门下只能新增部门");
            }
            parentOrgCode = parentOrg.getSysOrgCode();
            if (parentOrgCode == null || !parentOrgCode.matches("([0-9]{3}){1,16}")) {
                return R.fail(ResultCode.DATA_INCONSISTENT, "上级组织编码异常");
            }
            if (parentOrgCode.length() == 48) {
                return R.fail(ResultCode.HIERARCHY_DEPTH_EXCEEDED, "组织层级已达上限");
            }
        }
        String maxSysOrgCode = sysOrgService.getMaxSysOrgCodeByParentId(parentId);
        int next = maxSysOrgCode == null ? 1 : Integer.parseInt(maxSysOrgCode.substring(parentOrgCode.length())) + 1;
        if (next > 999) {
            return R.fail(ResultCode.SEQUENCE_EXHAUSTED, "同级组织编码已用尽");
        }
        SysOrg sysOrg = sysOrgConvert.toEntity(param);
        sysOrg.setSysOrgCode(parentId == null && maxSysOrgCode == null ? AdminConstant.DEFAULT_ROOT_ORG_CODE
                : parentOrgCode + String.format(Locale.ROOT, "%03d", next));
        return sysOrgService.save(sysOrg) ? R.ok(sysOrg.getSysOrgId()) : R.fail(ResultCode.DATA_WRITE_FAILED);
    }

    @Override
    @Transactional
    public R<String> doUpdateById(SysOrgUpdateParam param) {
        var sysOrg = sysOrgService.getOptById(param.getSysOrgId()).orElse(null);
        if (sysOrg == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        requireOrgManagementAccess(sysOrg, false);
        sysOrgConvert.toEntity(param, sysOrg);
        return sysOrgService.updateById(sysOrg) ? R.ok(sysOrg.getSysOrgId()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(SysOrgEnabledParam param) {
        var sysOrg = sysOrgService.getOptById(param.getSysOrgId()).orElse(null);
        if (sysOrg == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        requireOrgManagementAccess(sysOrg, true);
        return sysOrgService.updateEnabledById(sysOrg, param.getEnabled())
                ? R.ok(param.getEnabled()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Void> doDeleteById(String sysOrgId) {
        var sysOrg = sysOrgService.getOptById(sysOrgId).orElse(null);
        if (sysOrg == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        requireOrgManagementAccess(sysOrg, true);
        if (sysOrgService.existsByParentId(sysOrgId) || sysRightsService.existsBySysOrgId(sysOrgId)
                || sysRightsExtraService.existsBySysOrgId(sysOrgId)) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "请先处理下级组织、关联身份和额外组织");
        }
        return sysOrgService.deleteById(sysOrgId) ? R.ok() : R.fail(ResultCode.RESOURCE_NOT_FOUND);
    }

    private void requireOrgManagementAccess(SysOrg sysOrg, boolean protectCurrent) {
        LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
        if (!SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode())
                && (sysOrg.getSysOrgCode() == null || !sysOrg.getSysOrgCode().startsWith(loginUser.getSysOrgCode())
                || protectCurrent && loginUser.getSysOrgId().equals(sysOrg.getSysOrgId()))) {
            throw new AccessDeniedException("无权维护该组织");
        }
    }
}
