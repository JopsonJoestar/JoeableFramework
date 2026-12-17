package com.joeableframework.admin.modules.rights.facade.impl;

import com.joeableframework.admin.modules.rights.authorization.SysUserManagementPolicy;
import com.joeableframework.admin.common.enums.AdminUniqueKeyEnum;
import com.joeableframework.admin.modules.rights.convert.AdminNameContext;
import com.joeableframework.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.admin.modules.rights.credential.AccountCredentialRevoker;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserPageQuery;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserResetPwdParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysUserDetail;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysUserRow;
import com.joeableframework.admin.modules.rights.domain.entity.SysRights;
import com.joeableframework.admin.modules.rights.domain.entity.SysRightsExtra;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.event.SysUserDisplayChanged;
import com.joeableframework.admin.modules.rights.facade.ISysUserFacade;
import com.joeableframework.admin.modules.rights.service.ISysRightsExtraService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.security.constant.SecurityConstant;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class SysUserFacade implements ISysUserFacade {

    private final ISysUserService sysUserService;
    private final SysUserConvert sysUserConvert;
    private final PasswordEncoder passwordEncoder;
    private final AccountCredentialRevoker accountCredentialRevoker;
    private final ISysRightsService sysRightsService;
    private final ISysRightsExtraService sysRightsExtraService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public PageResult<SysUserRow> doPageGrid(SysUserPageQuery query) {
        PageResult<SysUser> users = sysUserService.listPage(query);
        var names = loadAuditNames(users.getItems());
        return new PageResult<>(sysUserConvert.toRows(users.getItems(), names), users.getTotal());
    }

    @Override
    public @Nullable SysUserDetail doGetById(String sysUserId) {
        return sysUserService.getManagementDetail(sysUserId,
                        SysUserManagementPolicy.canManageAccounts(SecurityUtil.requireLoginUser()))
                .map(user -> sysUserConvert.toDetail(user, loadAuditNames(List.of(user))))
                .orElse(null);
    }

    @Override
    @Transactional
    public R<String> doCreate(SysUserCreateParam param) {
        SysUserManagementPolicy.requireAccountAccess(SecurityUtil.requireLoginUser());
        SysUser sysUser = sysUserConvert.toEntity(param);
        String pwdHash = passwordEncoder.encode(param.getSysUserPwd());

        if (sysUserService.existsBySysUserCode(sysUser.getSysUserCode())) {
            return R.fail(ResultCode.DUPLICATE_RECORD, AdminUniqueKeyEnum.USER_CODE.getMessage());
        }

        sysUser.setSysUserPwd(pwdHash);
        if (!AdminUniqueKeyEnum.USER_CODE.write(() -> sysUserService.save(sysUser))) {
            return R.fail(ResultCode.DATA_WRITE_FAILED);
        }
        return R.ok(sysUser.getSysUserId());
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doUpdateById(SysUserUpdateParam param) {
        requireAccountWrite(param.getSysUserId(), false);
        SysUser sysUser = sysUserService.getOptById(param.getSysUserId()).orElse(null);
        if (sysUser == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        sysUserConvert.toEntity(param, sysUser);
        if (!sysUserService.updateById(sysUser)) {
            return R.fail(ResultCode.VERSION_CONFLICT, "用户状态已变化，请刷新后重试");
        }
        eventPublisher.publishEvent(new SysUserDisplayChanged(sysUser.getSysUserId()));
        return R.ok(sysUser.getSysUserId());
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Boolean> doEnabledById(SysUserEnabledParam param) {
        requireAccountWrite(param.getSysUserId(), !param.getEnabled());
        SysUser sysUser = sysUserService.getOptById(param.getSysUserId()).orElse(null);
        if (sysUser == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        Boolean enabled = param.getEnabled();
        if (!sysUserService.updateEnabledById(sysUser, enabled)) {
            return R.fail(ResultCode.VERSION_CONFLICT, "用户状态已变化，请刷新后重试");
        }
        if (Boolean.FALSE.equals(enabled)) {
            accountCredentialRevoker.revokeAllByUserId(sysUser.getSysUserId());
        }
        return R.ok(enabled);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Void> doResetPwd(SysUserResetPwdParam param) {
        requireAccountWrite(param.getSysUserId(), false);
        SysUser sysUser = sysUserService.getOptById(param.getSysUserId()).orElse(null);
        if (sysUser == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        String pwdHash = passwordEncoder.encode(param.getSysUserPwd());
        if (!sysUserService.updatePwdHashById(sysUser, pwdHash)) {
            return R.fail(ResultCode.VERSION_CONFLICT, "用户状态已变化，请刷新后重试");
        }
        accountCredentialRevoker.revokeAllByUserId(sysUser.getSysUserId());
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Void> doDeleteById(String sysUserId) {
        requireAccountWrite(sysUserId, true);
        SysUser sysUser = sysUserService.getOptById(sysUserId).orElse(null);
        if (sysUser == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        if (!sysUserService.deleteById(sysUser.getSysUserId())) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        var sysRightsIds = sysRightsService.listAssignmentsBySysUserId(sysUser.getSysUserId()).stream()
                .map(SysRights::getSysRightsId).toList();
        for (SysRightsExtra extra : sysRightsExtraService.listBySysRightsIds(sysRightsIds)) {
            if (!sysRightsExtraService.deleteById(extra.getSysRightsExtraId())) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "删除额外组织失败");
            }
        }
        for (String id : sysRightsIds) {
            if (!sysRightsService.deleteById(id)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "删除权限身份失败");
            }
        }
        accountCredentialRevoker.revokeAllByUserId(sysUser.getSysUserId());
        eventPublisher.publishEvent(new SysUserDisplayChanged(sysUser.getSysUserId()));
        return R.ok();
    }

    private AdminNameContext loadAuditNames(List<SysUser> users) {
        var ids = users.stream().flatMap(user -> Stream.of(user.getCreateId(), user.getUpdateId())).toList();
        return AdminNameContext.forUsers(sysUserService.listDisplayByIds(ids));
    }

    private void requireAccountWrite(String userId, boolean removing) {
        var loginUser = SecurityUtil.requireLoginUser();
        SysUserManagementPolicy.requireAccountAccess(loginUser);
        boolean admin = SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode());
        if (!SysUserManagementPolicy.canModify(loginUser, userId,
                !admin && sysRightsService.hasAdministratorIdentity(userId))) {
            throw new AccessDeniedException("无权维护该账号");
        }
        if (admin && removing) {
            SysUserManagementPolicy.requireOtherAdministrator(userId, sysRightsService.lockActiveAdministratorUserIds());
        }
    }
}
