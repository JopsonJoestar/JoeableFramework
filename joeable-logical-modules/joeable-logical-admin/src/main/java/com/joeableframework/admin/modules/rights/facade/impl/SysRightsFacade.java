package com.joeableframework.admin.modules.rights.facade.impl;

import cn.hutool.core.collection.CollUtil;
import com.joeableframework.admin.modules.rights.convert.SysOrgConvert;
import com.joeableframework.admin.modules.rights.convert.SysRightsConvert;
import com.joeableframework.admin.modules.rights.convert.SysRoleConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsOptions;
import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.admin.modules.rights.domain.entity.SysRights;
import com.joeableframework.admin.modules.rights.domain.entity.SysRightsExtra;
import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.admin.modules.rights.facade.ISysRightsFacade;
import com.joeableframework.admin.modules.rights.service.ISysOrgService;
import com.joeableframework.admin.modules.rights.service.ISysRightsExtraService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.ISysRoleService;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.datascope.authorization.DataScopeEnum;
import com.joeableframework.security.constant.SecurityConstant;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysRightsFacade implements ISysRightsFacade {

    private final ISysUserService sysUserService;
    private final ISysRightsService sysRightsService;
    private final ISysRightsExtraService sysRightsExtraService;
    private final ISysOrgService sysOrgService;
    private final ISysRoleService sysRoleService;
    private final SysRightsConvert sysRightsConvert;
    private final SysOrgConvert sysOrgConvert;
    private final SysRoleConvert sysRoleConvert;

    @Override
    public R<SysRightsOptions> doList(String sysUserId) {
        sysUserService.requireUserManagementAccess(sysUserId);
        if (!sysUserService.existsBySysUserId(sysUserId)) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
        boolean admin = SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode());
        var allOrgs = sysOrgService.listOrdered();
        var allRoles = sysRoleService.listOrdered();
        var orgNames = allOrgs.stream().collect(Collectors.toMap(SysOrg::getSysOrgId, SysOrg::getSysOrgName));
        var roleNames = allRoles.stream().collect(Collectors.toMap(SysRole::getSysRoleId, SysRole::getSysRoleName));
        var assignments = sysRightsService.listAssignmentsBySysUserId(sysUserId);
        var sysRightsIds = assignments.stream().map(SysRights::getSysRightsId).toList();
        var extraOrgIds = sysRightsExtraService.listBySysRightsIds(sysRightsIds).stream()
                .collect(Collectors.groupingBy(SysRightsExtra::getSysRightsId,
                        Collectors.mapping(SysRightsExtra::getSysOrgId, Collectors.toList())));
        var rows = assignments.stream().map(row -> sysRightsConvert.toRow(row, orgNames.get(row.getSysOrgId()),
                roleNames.get(row.getSysRoleId()), extraOrgIds.getOrDefault(row.getSysRightsId(), List.of()))).toList();
        var orgOptions = allOrgs.stream().filter(o -> admin || o.getSysOrgCode() != null
                && o.getSysOrgCode().startsWith(loginUser.getSysOrgCode())).map(sysOrgConvert::toRow).toList();
        var roleOptions = allRoles.stream().filter(r -> admin || loginUser.getSysRoleId().equals(r.getParentId()))
                .map(sysRoleConvert::toRow).toList();
        orgOptions.forEach(o -> o.setRemark(null));
        roleOptions.forEach(r -> r.setRemark(null));
        DataScopeEnum dataScope = admin ? DataScopeEnum.ALL : sysRightsService.getOptById(loginUser.getSysRightsId())
                .map(SysRights::getDataScope).orElseThrow(() -> new AccessDeniedException("当前身份无数据范围"));
        return R.ok(new SysRightsOptions(rows, orgOptions, roleOptions, dataScope, List.copyOf(loginUser.getSysOrgCodes())));
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doCreate(SysRightsCreateParam param) {
        String userId = param.getSysUserId();
        sysUserService.requireUserManagementAccess(userId);
        var sysUser = sysUserService.getOptById(userId).orElse(null);
        if (sysUser == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        SysRights sysRights = sysRightsConvert.toEntity(param);
        sysRights.setSysUserId(sysUser.getSysUserId());
        List<String> extraOrgIds = CollUtil.emptyIfNull(param.getExtraOrgIds());
        R<String> error = validateAssignment(sysRights, extraOrgIds);
        if (error != null) {
            return error;
        }
        if (sysRightsService.existsByLogicalKey(
                sysRights.getSysUserId(), sysRights.getSysOrgId(), sysRights.getSysRoleId())) {
            return R.fail(ResultCode.DUPLICATE_RECORD, "相同组织和角色的身份已存在");
        }
        if (!sysRightsService.save(sysRights)) {
            return R.fail(ResultCode.DATA_WRITE_FAILED);
        }
        saveExtraOrgs(sysRights.getSysRightsId(), extraOrgIds);
        return R.ok(sysRights.getSysRightsId());
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doUpdateById(SysRightsUpdateParam param) {
        var sysRights = sysRightsService.getOptById(param.getSysRightsId()).orElse(null);
        if (sysRights == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        sysUserService.requireUserManagementAccess(sysRights.getSysUserId());
        sysRightsConvert.toEntity(param, sysRights);
        R<String> error = validateAssignment(sysRights, param.getExtraOrgIds());
        if (error != null) {
            return error;
        }
        if (!sysRightsService.updateById(sysRights)) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        saveExtraOrgs(sysRights.getSysRightsId(), param.getExtraOrgIds());
        return R.ok(sysRights.getSysRightsId());
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Boolean> doEnabledById(SysRightsEnabledParam param) {
        var sysRights = sysRightsService.getOptById(param.getSysRightsId()).orElse(null);
        if (sysRights == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        sysUserService.requireUserManagementAccess(sysRights.getSysUserId());
        if (param.getEnabled()) {
            var extraOrgIds = sysRightsExtraService.listBySysRightsIds(List.of(sysRights.getSysRightsId())).stream()
                    .map(SysRightsExtra::getSysOrgId).toList();
            R<Boolean> error = validateAssignment(sysRights, extraOrgIds);
            if (error != null) {
                return error;
            }
        }
        return sysRightsService.updateEnabledById(sysRights, param.getEnabled())
                ? R.ok(param.getEnabled()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Void> doDeleteById(String sysRightsId) {
        var sysRights = sysRightsService.getOptById(sysRightsId).orElse(null);
        if (sysRights == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        sysUserService.requireUserManagementAccess(sysRights.getSysUserId());
        if (!sysRightsService.deleteById(sysRightsId)) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        saveExtraOrgs(sysRights.getSysRightsId(), List.of());
        return R.ok();
    }

    private <T> @Nullable R<T> validateAssignment(SysRights sysRights, List<String> extraOrgIds) {
        if (sysRights.getDataScope() == null) {
            throw new AccessDeniedException("权限身份无有效数据范围");
        }
        var sysRole = sysRoleService.getOptById(sysRights.getSysRoleId()).orElse(null);
        var sysOrg = sysOrgService.getOptById(sysRights.getSysOrgId()).orElse(null);
        if (sysRole == null || sysOrg == null || !sysRole.getSysRoleId().equals(sysRights.getSysRoleId())
                || !sysOrg.getSysOrgId().equals(sysRights.getSysOrgId())) {
            return R.fail(ResultCode.INVALID_REFERENCE, "关联角色或组织无效");
        }
        if (!Boolean.TRUE.equals(sysRole.getEnabled()) || !Boolean.TRUE.equals(sysOrg.getEnabled())) {
            return R.fail(ResultCode.RESOURCE_DISABLED, "关联角色或组织已停用");
        }
        var uniqueOrgIds = new HashSet<>(extraOrgIds);
        if (uniqueOrgIds.size() != extraOrgIds.size()) {
            return R.fail(ResultCode.DUPLICATE_ITEM, "额外组织重复");
        }
        List<SysOrg> extraOrgs = sysOrgService.listByIds(extraOrgIds);
        if (extraOrgs.size() != uniqueOrgIds.size() || extraOrgs.stream().anyMatch(org ->
                !Boolean.TRUE.equals(org.getEnabled()) || !uniqueOrgIds.contains(org.getSysOrgId()))) {
            return R.fail(ResultCode.INVALID_REFERENCE, "额外组织无效");
        }
        LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
        if (SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode())) {
            return null;
        }
        String loginOrgCode = loginUser.getSysOrgCode();
        String sysOrgCode = sysOrg.getSysOrgCode();
        if (!loginUser.getSysRoleId().equals(sysRole.getParentId()) || sysOrgCode == null || !sysOrgCode.startsWith(loginOrgCode)) {
            throw new AccessDeniedException("只能分配范围内的组织和直接下级角色");
        }
        DataScopeEnum dataScope = sysRightsService.getOptById(loginUser.getSysRightsId()).map(SysRights::getDataScope)
                .orElseThrow(() -> new AccessDeniedException("当前身份无数据范围"));
        boolean includeChildren = dataScope == DataScopeEnum.SUBTREE || dataScope == DataScopeEnum.ALL;
        boolean allowed = switch (sysRights.getDataScope()) {
            case SELF -> true;
            case DEPARTMENT -> includeChildren || dataScope == DataScopeEnum.DEPARTMENT && sysOrgCode.equals(loginOrgCode)
                    || loginUser.getSysOrgCodes().contains(sysOrgCode);
            case SUBTREE -> includeChildren;
            case ALL -> dataScope == DataScopeEnum.ALL;
        };
        if (!allowed) {
            throw new AccessDeniedException("数据范围超出当前身份");
        }
        for (SysOrg extraOrg : extraOrgs) {
            String extraCode = extraOrg.getSysOrgCode();
            if (extraCode == null || !extraCode.startsWith(loginOrgCode)) {
                throw new AccessDeniedException("额外组织超出当前组织层级");
            }
            boolean allowedOrg = includeChildren || dataScope == DataScopeEnum.DEPARTMENT && loginOrgCode.equals(extraCode)
                    || loginUser.getSysOrgCodes().contains(extraCode);
            if (!allowedOrg) {
                throw new AccessDeniedException("额外组织超出当前身份的数据范围");
            }
        }
        return null;
    }

    private void saveExtraOrgs(String sysRightsId, List<String> extraOrgIds) {
        var add = new HashSet<>(extraOrgIds);
        for (var existing : sysRightsExtraService.listBySysRightsIds(List.of(sysRightsId))) {
            if (!add.remove(existing.getSysOrgId()) && !sysRightsExtraService.deleteById(existing.getSysRightsExtraId())) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "撤销额外组织失败");
            }
        }
        for (String orgId : add) {
            var sysRightsExtra = new SysRightsExtra();
            sysRightsExtra.setSysRightsId(sysRightsId);
            sysRightsExtra.setSysOrgId(orgId);
            if (!sysRightsExtraService.save(sysRightsExtra)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "保存额外组织失败");
            }
        }
    }
}
