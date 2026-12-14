package com.joeableframework.admin.modules.rights.facade.impl;

import com.joeableframework.admin.modules.rights.convert.SysUserConvert;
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
import com.joeableframework.admin.modules.rights.facade.ISysUserFacade;
import com.joeableframework.admin.modules.rights.service.ISysRightsExtraService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SysUserFacade implements ISysUserFacade {

    private final ISysUserService sysUserService;
    private final SysUserConvert sysUserConvert;
    private final PasswordEncoder passwordEncoder;
    private final LoginCredentialStore loginCredentialStore;
    private final ISysRightsService sysRightsService;
    private final ISysRightsExtraService sysRightsExtraService;

    @Override
    public PageResult<SysUserRow> doPageGrid(SysUserPageQuery query) {
        PageResult<SysUser> users = sysUserService.listPage(query);
        return new PageResult<>(users.getItems().stream().map(sysUserConvert::toRow).toList(), users.getTotal());
    }

    @Override
    public @Nullable SysUserDetail doGetById(String sysUserId) {
        sysUserService.requireUserManagementAccess(sysUserId);
        return sysUserService.getOptById(sysUserId)
                .map(sysUserConvert::toDetail)
                .orElse(null);
    }

    @Override
    @Transactional
    public R<String> doCreate(SysUserCreateParam param) {
        SysUser sysUser = sysUserConvert.toEntity(param);
        String pwdHash = passwordEncoder.encode(param.getSysUserPwd());

        if (sysUserService.existsBySysUserCode(sysUser.getSysUserCode())) {
            return R.fail(ResultCode.DUPLICATE_RECORD, "登录账号已存在");
        }

        sysUser.setSysUserPwd(pwdHash);
        if (!sysUserService.save(sysUser)) {
            return R.fail(ResultCode.DATA_WRITE_FAILED);
        }
        return R.ok(sysUser.getSysUserId());
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doUpdateById(SysUserUpdateParam param) {
        sysUserService.requireUserManagementAccess(param.getSysUserId());
        SysUser sysUser = sysUserService.getOptById(param.getSysUserId()).orElse(null);
        if (sysUser == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        sysUserConvert.toEntity(param, sysUser);
        if (!sysUserService.updateById(sysUser)) {
            return R.fail(ResultCode.VERSION_CONFLICT, "用户状态已变化，请刷新后重试");
        }
        return R.ok(sysUser.getSysUserId());
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Boolean> doEnabledById(SysUserEnabledParam param) {
        sysUserService.requireUserManagementAccess(param.getSysUserId());
        SysUser sysUser = sysUserService.getOptById(param.getSysUserId()).orElse(null);
        if (sysUser == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        Boolean enabled = param.getEnabled();
        if (!sysUserService.updateEnabledById(sysUser, enabled)) {
            return R.fail(ResultCode.VERSION_CONFLICT, "用户状态已变化，请刷新后重试");
        }
        if (Boolean.FALSE.equals(enabled)) {
            loginCredentialStore.revokeAllByUserId(sysUser.getSysUserId());
        }
        return R.ok(enabled);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Void> doResetPwd(SysUserResetPwdParam param) {
        sysUserService.requireUserManagementAccess(param.getSysUserId());
        SysUser sysUser = sysUserService.getOptById(param.getSysUserId()).orElse(null);
        if (sysUser == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        String pwdHash = passwordEncoder.encode(param.getSysUserPwd());
        if (!sysUserService.updatePwdHashById(sysUser, pwdHash)) {
            return R.fail(ResultCode.VERSION_CONFLICT, "用户状态已变化，请刷新后重试");
        }
        loginCredentialStore.revokeAllByUserId(sysUser.getSysUserId());
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Void> doDeleteById(String sysUserId) {
        sysUserService.requireUserManagementAccess(sysUserId);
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
        loginCredentialStore.revokeAllByUserId(sysUser.getSysUserId());
        return R.ok();
    }
}
