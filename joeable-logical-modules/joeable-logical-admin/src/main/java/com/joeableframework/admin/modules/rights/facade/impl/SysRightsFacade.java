package com.joeableframework.admin.modules.rights.facade.impl;

import cn.hutool.core.collection.CollUtil;
import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.common.enums.AdminUniqueKeyEnum;
import com.joeableframework.admin.modules.rights.authorization.SysRightsManagementPolicy;
import com.joeableframework.admin.modules.rights.authorization.SysRightsManagementPolicy.Access;
import com.joeableframework.admin.modules.rights.authorization.SysUserManagementPolicy;
import com.joeableframework.admin.modules.rights.convert.AdminNameContext;
import com.joeableframework.admin.modules.rights.convert.SysOrgConvert;
import com.joeableframework.admin.modules.rights.convert.SysRightsConvert;
import com.joeableframework.admin.modules.rights.convert.SysRoleConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysRightsUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysOrgRow;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsOptions;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsRow;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRoleRow;
import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.admin.modules.rights.domain.entity.SysRights;
import com.joeableframework.admin.modules.rights.domain.entity.SysRightsExtra;
import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.admin.modules.rights.facade.ISysRightsFacade;
import com.joeableframework.admin.modules.rights.hierarchy.HierarchyCodeAllocator;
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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.BiPredicate;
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
        if (!sysUserService.existsBySysUserId(sysUserId)) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        var loginUser = SecurityUtil.requireLoginUser();
        var policy = managementPolicy(loginUser, sysUserId);
        boolean admin = policy.getRoleScope().isAdministrator();
        var assignments = sysRightsService.listAssignmentsBySysUserId(sysUserId);
        var assignmentIds = assignments.stream().map(SysRights::getSysRightsId).toList();
        var extras = sysRightsExtraService.listBySysRightsIds(assignmentIds).stream()
                .collect(Collectors.groupingBy(SysRightsExtra::getSysRightsId,
                        () -> new TreeMap<>(String.CASE_INSENSITIVE_ORDER), Collectors.toList()));

        // 选项查询同时返回停用记录和当前角色用于回显，范围外的关联不进入响应。
        var orgs = sysOrgService.listAssignmentOptions(admin ? null : loginUser.getSysOrgCode());
        var roles = sysRoleService.listAssignmentOptions(admin ? null : loginUser.getSysRoleCode());
        var orgById = new TreeMap<String, SysOrg>(Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER));
        var roleById = new TreeMap<String, SysRole>(Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER));
        orgs.forEach(org -> orgById.put(org.getSysOrgId(), org));
        roles.forEach(role -> roleById.put(role.getSysRoleId(), role));
        var orgOptions = orgs.stream().filter(o -> policy.getOrgScope().contains(o.getSysOrgCode()))
                .map(sysOrgConvert::toRow).toList();
        var roleOptions = roles.stream().filter(policy.getRoleScope()::canAssign).map(sysRoleConvert::toRow).toList();
        var orgIds = AdminNameContext.resolveTreeIds(orgOptions, SysOrgRow::getSysOrgId,
                SysOrgRow::getParentId, SysOrgRow::setParentId);
        AdminNameContext.resolveTreeIds(roleOptions, SysRoleRow::getSysRoleId,
                SysRoleRow::getParentId, SysRoleRow::setParentId);

        var rows = new ArrayList<SysRightsRow>();
        for (SysRights assignment : assignments) {
            var org = orgById.get(assignment.getSysOrgId());
            var role = roleById.get(assignment.getSysRoleId());
            var details = extras.getOrDefault(assignment.getSysRightsId(), List.of());
            var extraOrgs = details.stream().map(e -> orgById.get(e.getSysOrgId())).toList();
            var access = policy.access(org, role, assignment.getDataScope(), extraOrgs);
            if (access == Access.HIDDEN) {
                continue;
            }
            boolean editable = access == Access.MANAGEABLE;
            var extraIds = editable ? details.stream().map(e -> orgIds.getOrDefault(e.getSysOrgId(), e.getSysOrgId()))
                    .toList() : List.<String>of();
            var row = sysRightsConvert.toRow(assignment, extraIds, org, role);
            row.setManageable(editable);
            if (editable) {
                if (org != null) {
                    row.setSysOrgId(org.getSysOrgId());
                }
                if (role != null) {
                    row.setSysRoleId(role.getSysRoleId());
                }
            } else {
                row.setSysOrgId(null);
                row.setSysRoleId(null);
                row.setSysUserId(null);
                row.setDataScope(null);
                row.setReadOnlyReason(!policy.isWritable() ? "protectedAccount"
                        : role != null && loginUser.getSysRoleId().equalsIgnoreCase(role.getSysRoleId())
                        ? "sameRole" : "outsideScope");
            }
            rows.add(row);
        }
        boolean canCreate = policy.isWritable() && orgOptions.stream().anyMatch(o -> Boolean.TRUE.equals(o.getEnabled()))
                && roleOptions.stream().anyMatch(role -> Boolean.TRUE.equals(role.getEnabled()));
        return R.ok(new SysRightsOptions(rows, orgOptions, roleOptions, policy.getDataScope(),
                loginUser.getSysOrgCodes().stream().filter(policy.getOrgScope()::contains).toList(), canCreate));
    }

    private SysRightsManagementPolicy managementPolicy(LoginUserDetails loginUser, String userId) {
        boolean admin = SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode());
        boolean writable = SysUserManagementPolicy.canModify(loginUser, userId,
                !admin && sysRightsService.hasAdministratorIdentity(userId));
        DataScopeEnum scope = admin ? DataScopeEnum.ALL : sysRightsService.getOptById(loginUser.getSysRightsId())
                .map(SysRights::getDataScope).orElseThrow(() -> new AccessDeniedException("当前身份无数据范围"));
        return new SysRightsManagementPolicy(loginUser, scope, writable);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doCreate(SysRightsCreateParam param) {
        String userId = param.getSysUserId();
        var sysUser = sysUserService.getOptById(userId).orElse(null);
        if (sysUser == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        var policy = managementPolicy(SecurityUtil.requireLoginUser(), sysUser.getSysUserId());
        if (!policy.isWritable()) {
            throw new AccessDeniedException("无权维护该账号的身份");
        }
        SysRights sysRights = sysRightsConvert.toEntity(param);
        sysRights.setSysUserId(sysUser.getSysUserId());
        var extraOrgs = new ArrayList<SysOrg>();
        R<String> error = validateAssignment(policy, sysRights, CollUtil.emptyIfNull(param.getExtraOrgIds()), false, extraOrgs);
        if (error != null) {
            return error;
        }
        if (sysRightsService.existsByLogicalKey(
                sysRights.getSysUserId(), sysRights.getSysOrgId(), sysRights.getSysRoleId())) {
            return R.fail(ResultCode.DUPLICATE_RECORD, AdminUniqueKeyEnum.RIGHTS.getMessage());
        }
        if (!AdminUniqueKeyEnum.RIGHTS.write(() -> sysRightsService.save(sysRights))) {
            return R.fail(ResultCode.DATA_WRITE_FAILED);
        }
        saveExtraOrgs(sysRights.getSysRightsId(), List.of(), extraOrgs);
        return R.ok(sysRights.getSysRightsId());
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doUpdateById(SysRightsUpdateParam param) {
        var sysRights = sysRightsService.getOptById(param.getSysRightsId()).orElse(null);
        if (sysRights == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        var policy = managementPolicy(SecurityUtil.requireLoginUser(), sysRights.getSysUserId());
        var existing = requireStoredAccess(policy, sysRights);
        sysRightsConvert.toEntity(param, sysRights);
        var extraOrgs = new ArrayList<SysOrg>();
        R<String> error = validateAssignment(policy, sysRights, param.getExtraOrgIds(), false, extraOrgs);
        if (error != null) {
            return error;
        }
        if (!sysRightsService.updateById(sysRights)) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        saveExtraOrgs(sysRights.getSysRightsId(), existing, extraOrgs);
        return R.ok(sysRights.getSysRightsId());
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Boolean> doEnabledById(SysRightsEnabledParam param) {
        var admins = lockAdministrators(!param.getEnabled());
        var sysRights = sysRightsService.getOptById(param.getSysRightsId()).orElse(null);
        if (sysRights == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        var policy = managementPolicy(SecurityUtil.requireLoginUser(), sysRights.getSysUserId());
        var existing = requireStoredAccess(policy, sysRights);
        if (param.getEnabled()) {
            var extraOrgIds = existing.stream().map(SysRightsExtra::getSysOrgId).toList();
            R<Boolean> error = validateAssignment(policy, sysRights, extraOrgIds, true, new ArrayList<>());
            if (error != null) {
                return error;
            }
        } else {
            protectAdministrator(sysRights, admins);
        }
        return sysRightsService.updateEnabledById(sysRights, param.getEnabled())
                ? R.ok(param.getEnabled()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Void> doDeleteById(String sysRightsId) {
        var admins = lockAdministrators(true);
        var sysRights = sysRightsService.getOptById(sysRightsId).orElse(null);
        if (sysRights == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        var policy = managementPolicy(SecurityUtil.requireLoginUser(), sysRights.getSysUserId());
        var existing = requireStoredAccess(policy, sysRights);
        protectAdministrator(sysRights, admins);
        if (!sysRightsService.deleteById(sysRights.getSysRightsId())) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        saveExtraOrgs(sysRights.getSysRightsId(), existing, List.of());
        return R.ok();
    }

    private List<String> lockAdministrators(boolean removing) {
        return removing && SecurityConstant.ADMINISTRATOR.equals(SecurityUtil.requireLoginUser().getSysRoleCode())
                ? sysRightsService.lockActiveAdministratorUserIds() : List.of();
    }

    private void protectAdministrator(SysRights target, List<String> admins) {
        if (admins.stream().anyMatch(id -> id.equalsIgnoreCase(target.getSysUserId()))
                && sysRoleService.getOptById(target.getSysRoleId())
                .map(role -> SecurityConstant.ADMINISTRATOR.equals(role.getSysRoleCode())).orElse(false)) {
            SysUserManagementPolicy.requireOtherAdministrator(target.getSysUserId(), admins);
        }
    }

    /** 完整比对数据库中的原授权，不能用提交的较小范围覆盖只读身份。 */
    private List<SysRightsExtra> requireStoredAccess(SysRightsManagementPolicy policy, SysRights target) {
        if (!policy.isWritable()) {
            throw new AccessDeniedException("无权维护该账号的身份");
        }
        var existing = sysRightsExtraService.listBySysRightsIds(List.of(target.getSysRightsId()));
        if (!policy.getRoleScope().isAdministrator()) {
            var org = sysOrgService.getOptById(target.getSysOrgId()).orElse(null);
            var role = sysRoleService.getOptById(target.getSysRoleId()).orElse(null);
            var ids = existing.stream().map(SysRightsExtra::getSysOrgId).toList();
        var extras = sysOrgService.listByIds(ids);
            if (extras.size() != ids.size()) {
                throw new AccessDeniedException("额外组织关联无效");
            }
            policy.requireManagement(org, role, target.getDataScope(), extras);
        }
        return existing;
    }

    private <T> @Nullable R<T> validateAssignment(SysRightsManagementPolicy policy, SysRights sysRights,
                                                  List<String> extraOrgIds,
                                                  boolean storedExtras, List<SysOrg> extraOrgs) {
        if (sysRights.getDataScope() == null) {
            throw new AccessDeniedException("权限身份无有效数据范围");
        }
        var sysRole = sysRoleService.getOptById(sysRights.getSysRoleId()).orElse(null);
        var sysOrg = sysOrgService.getOptById(sysRights.getSysOrgId()).orElse(null);
        // 新增时精确匹配请求主键。编辑和启用读取不可变的历史关联。
        BiPredicate<String, String> matches = sysRights.getSysRightsId() == null ? String::equals : String::equalsIgnoreCase;
        if (sysRole == null || sysOrg == null || !matches.test(sysRole.getSysRoleId(), sysRights.getSysRoleId())
                || !matches.test(sysOrg.getSysOrgId(), sysRights.getSysOrgId())) {
            return R.fail(ResultCode.INVALID_REFERENCE, "关联角色或组织无效");
        }
        if (!Boolean.TRUE.equals(sysRole.getEnabled()) || !Boolean.TRUE.equals(sysOrg.getEnabled())) {
            return R.fail(ResultCode.RESOURCE_DISABLED, "关联角色或组织已停用");
        }
        if (storedExtras && extraOrgIds.stream().anyMatch(Objects::isNull)) {
            return R.fail(ResultCode.INVALID_REFERENCE, "额外组织无效");
        }
        Set<String> uniqueOrgIds = storedExtras ? new TreeSet<>(String.CASE_INSENSITIVE_ORDER) : new HashSet<>();
        uniqueOrgIds.addAll(extraOrgIds);
        if (uniqueOrgIds.size() != extraOrgIds.size()) {
            return R.fail(ResultCode.DUPLICATE_ITEM, "额外组织重复");
        }
        extraOrgs.addAll(sysOrgService.listByIds(extraOrgIds));
        if (extraOrgs.size() != uniqueOrgIds.size() || extraOrgs.stream().anyMatch(org ->
                !Boolean.TRUE.equals(org.getEnabled()) || !uniqueOrgIds.contains(org.getSysOrgId()))) {
            return R.fail(ResultCode.INVALID_REFERENCE, "额外组织无效");
        }
        if (policy.getRoleScope().isAdministrator()) {
            if (!HierarchyCodeAllocator.isValid(sysRole.getSysRoleCode())) {
                return R.fail(ResultCode.DATA_INCONSISTENT, "关联角色编码异常");
            }
            if (!HierarchyCodeAllocator.isValid(sysOrg.getSysOrgCode())
                    || extraOrgs.stream().anyMatch(org -> !HierarchyCodeAllocator.isValid(org.getSysOrgCode()))) {
                return R.fail(ResultCode.DATA_INCONSISTENT, "关联组织编码异常");
            }
            if (SecurityConstant.ADMINISTRATOR.equals(sysRole.getSysRoleCode())
                    && !AdminConstant.ROOT_CODE.equals(sysOrg.getSysOrgCode())) {
                throw new AccessDeniedException("超级管理员身份仅允许归属总组织");
            }
        }
        policy.requireManagement(sysOrg, sysRole, sysRights.getDataScope(), extraOrgs);
        return null;
    }

    private void saveExtraOrgs(String sysRightsId, List<SysRightsExtra> previous, List<SysOrg> extraOrgs) {
        var add = new TreeMap<String, SysOrg>(Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER));
        extraOrgs.forEach(org -> add.put(org.getSysOrgId(), org));
        for (var existing : previous) {
            if (add.remove(existing.getSysOrgId()) == null && !sysRightsExtraService.deleteById(existing.getSysRightsExtraId())) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "撤销额外组织失败");
            }
        }
        for (SysOrg org : add.values()) {
            var sysRightsExtra = new SysRightsExtra();
            sysRightsExtra.setSysRightsId(sysRightsId);
            sysRightsExtra.setSysOrgId(org.getSysOrgId());
            sysRightsExtra.setSysOrgCode(org.getSysOrgCode());
            if (!AdminUniqueKeyEnum.RIGHTS_EXTRA.write(() -> sysRightsExtraService.save(sysRightsExtra))) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "保存额外组织失败");
            }
        }
    }
}
