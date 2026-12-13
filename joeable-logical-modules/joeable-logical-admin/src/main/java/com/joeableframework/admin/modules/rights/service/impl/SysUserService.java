package com.joeableframework.admin.modules.rights.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserPageQuery;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.mybatisplus.service.CrudService;
import com.joeableframework.security.constant.SecurityConstant;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import org.jspecify.annotations.Nullable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class SysUserService extends CrudService<SysUserMapper, SysUser> implements ISysUserService {

    @Override
    public PageResult<SysUser> listPage(SysUserPageQuery query) {
        LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
        boolean admin = SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode());
        Page<SysUser> page = Page.of(query.getPage(), query.getPageSize());
        Page<SysUser> result = getBaseMapper().listManageablePage(page, query, admin ? null : loginUser);
        return new PageResult<>(result.getRecords(), result.getTotal());
    }

    @Override
    public void requireUserManagementAccess(String sysUserId) {
        LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
        if (!SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode())
                && !getBaseMapper().existsManageableUserBySysUserId(sysUserId, loginUser)) {
            throw new AccessDeniedException("无权管理该用户");
        }
    }

    @Override
    public boolean existsBySysUserId(String sysUserId) {
        return exists(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getSysUserId, sysUserId));
    }

    @Override
    public boolean existsBySysUserCode(String sysUserCode) {
        return exists(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getSysUserCode, sysUserCode));
    }

    @Override
    public Optional<SysUser> getBySysUserCode(String sysUserCode) {
        return getOneOpt(Wrappers.<SysUser>lambdaQuery()
                .select(SysUser::getSysUserId, SysUser::getSysUserCode, SysUser::getSysUserName,
                        SysUser::getSysUserPwd, SysUser::getEnabled, SysUser::getLoginFailCount,
                        SysUser::getLoginFailStart, SysUser::getLoginLockedUntil, SysUser::getVersion)
                .eq(SysUser::getSysUserCode, sysUserCode));
    }

    @Override
    public boolean updateLoginFailuresById(SysUser sysUser, int loginFailCount, @Nullable LocalDateTime loginFailStart,
                                          @Nullable LocalDateTime loginLockedUntil) {
        return updateFieldsById(sysUser, fields -> fields
                .set(SysUser::getLoginFailCount, loginFailCount)
                .set(SysUser::getLoginFailStart, loginFailStart)
                .set(SysUser::getLoginLockedUntil, loginLockedUntil));
    }

    @Override
    public boolean updateLastLoginById(SysUser sysUser, LocalDateTime lastLoginTime, String lastLoginIp) {
        return updateFieldsById(sysUser, fields -> fields
                .set(SysUser::getLastLoginTime, lastLoginTime)
                .set(SysUser::getLastLoginIp, lastLoginIp));
    }

    @Override
    public boolean updateEnabledById(SysUser sysUser, Boolean enabled) {
        return updateFieldsById(sysUser, fields -> fields.set(SysUser::getEnabled, enabled));
    }

    @Override
    public boolean updatePwdHashById(SysUser sysUser, String pwdHash) {
        return updateFieldsById(sysUser, fields -> fields.set(SysUser::getSysUserPwd, pwdHash));
    }
}
