package com.joeableframework.admin.modules.rights.service;

import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserPageQuery;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.mybatisplus.service.ICrudService;
import org.jspecify.annotations.Nullable;

import java.time.LocalDateTime;
import java.util.Optional;

public interface ISysUserService extends ICrudService<SysUser> {

    PageResult<SysUser> listPage(SysUserPageQuery query);

    void requireUserManagementAccess(String sysUserId);

    boolean existsBySysUserId(String sysUserId);

    boolean existsBySysUserCode(String sysUserCode);

    Optional<SysUser> getBySysUserCode(String sysUserCode);

    boolean updateLoginFailuresById(SysUser sysUser, int loginFailCount, @Nullable LocalDateTime loginFailStart,
                                   @Nullable LocalDateTime loginLockedUntil);

    boolean updateLastLoginById(SysUser sysUser, LocalDateTime lastLoginTime, String lastLoginIp);

    boolean updateEnabledById(SysUser sysUser, Boolean enabled);

    boolean updatePwdHashById(SysUser sysUser, String pwdHash);
}
