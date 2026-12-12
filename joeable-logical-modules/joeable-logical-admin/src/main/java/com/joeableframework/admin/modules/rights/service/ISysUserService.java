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

    boolean existsCode(String sysUserCode);

    Optional<SysUser> getBySysUserCode(String sysUserCode);

    boolean updateLoginFailuresById(SysUser user, int loginFailCount, @Nullable LocalDateTime loginFailStart,
                                   @Nullable LocalDateTime loginLockedUntil);

    boolean updateLastLoginById(SysUser user, LocalDateTime lastLoginTime, String lastLoginIp);

    boolean updateEnabledById(SysUser user, Boolean enabled);

    boolean updatePwdHashById(SysUser user, String pwdHash);
}
