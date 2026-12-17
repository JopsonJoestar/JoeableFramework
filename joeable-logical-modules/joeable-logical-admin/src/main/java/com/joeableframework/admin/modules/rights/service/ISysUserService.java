package com.joeableframework.admin.modules.rights.service;

import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserPageQuery;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysUserDisplay;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.mybatisplus.service.ICrudService;
import org.jspecify.annotations.Nullable;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ISysUserService extends ICrudService<SysUser> {

    PageResult<SysUser> listPage(SysUserPageQuery query);

    @Nullable SysUserDisplay getDisplayById(@Nullable String sysUserId);

    List<SysUserDisplay> listDisplayByIds(Collection<String> sysUserIds);

    Optional<SysUser> getManagementDetail(String sysUserId, boolean full);

    boolean existsBySysUserId(String sysUserId);

    Optional<String> getAvatarFileIdById(String sysUserId);

    boolean updateProfileById(SysUser sysUser, String sysUserName, @Nullable String sysUserMobile,
                              @Nullable String sysUserEmail);

    boolean updateAvatarById(SysUser sysUser, @Nullable String avatarFileId);

    void clearAvatarByFileId(String sysFileId);

    boolean existsBySysUserCode(String sysUserCode);

    Optional<SysUser> getBySysUserCode(String sysUserCode);

    boolean updateLoginFailuresById(SysUser sysUser, int loginFailCount, @Nullable LocalDateTime loginFailStart,
                                    @Nullable LocalDateTime loginLockedUntil);

    boolean clearPasswordFailures(SysUser sysUser);

    boolean updateLastLoginById(SysUser sysUser, LocalDateTime lastLoginTime, String lastLoginIp);

    boolean updateEnabledById(SysUser sysUser, Boolean enabled);

    boolean updatePwdHashById(SysUser sysUser, String pwdHash);
}
