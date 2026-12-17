package com.joeableframework.admin.modules.rights.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.modules.rights.authorization.SysUserManagementPolicy;
import com.joeableframework.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserPageQuery;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysUserDisplay;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.mybatisplus.service.CrudService;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;

@Service
@RequiredArgsConstructor
public class SysUserService extends CrudService<SysUserMapper, SysUser> implements ISysUserService {

    private final SysUserConvert sysUserConvert;

    @Override
    @Cacheable(cacheNames = AdminConstant.SYS_USER_DISPLAY_CACHE, condition = "#p0 != null",
            key = "#p0.toLowerCase(T(java.util.Locale).ROOT)", unless = "#result == null")
    public @Nullable SysUserDisplay getDisplayById(@Nullable String sysUserId) {
        if (!StringUtils.hasText(sysUserId)) {
            return null;
        }
        return getOneOpt(Wrappers.<SysUser>lambdaQuery()
                .select(SysUser::getSysUserId, SysUser::getSysUserCode, SysUser::getSysUserName)
                .eq(SysUser::getSysUserId, sysUserId)).map(sysUserConvert::toDisplay).orElse(null);
    }

    @Override
    public List<SysUserDisplay> listDisplayByIds(Collection<String> sysUserIds) {
        var ids = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        sysUserIds.stream().filter(StringUtils::hasText).forEach(ids::add);
        if (ids.isEmpty()) {
            return List.of();
        }
        return list(Wrappers.<SysUser>lambdaQuery()
                .select(SysUser::getSysUserId, SysUser::getSysUserCode, SysUser::getSysUserName)
                .in(SysUser::getSysUserId, ids)).stream().map(sysUserConvert::toDisplay).toList();
    }

    @Override
    public PageResult<SysUser> listPage(SysUserPageQuery query) {
        boolean full = SysUserManagementPolicy.canManageAccounts(SecurityUtil.requireLoginUser());
        var filter = Wrappers.<SysUser>lambdaQuery()
                .select(SysUser.class, field -> switch (field.getColumn()) {
                    case "sys_user_code", "sys_user_name", "enabled", "avatar_file_id", "create_time" -> true;
                    case "sys_user_mobile", "sys_user_email", "last_login_time",
                         "create_id", "update_id", "update_time" -> full;
                    default -> false;
                })
                .eq(StringUtils.hasText(query.getSysUserCode()), SysUser::getSysUserCode, query.getSysUserCode())
                .like(StringUtils.hasText(query.getSysUserName()), SysUser::getSysUserName, query.getSysUserName())
                .eq(query.getEnabled() != null, SysUser::getEnabled, query.getEnabled())
                .orderByDesc(SysUser::getCreateTime, SysUser::getSysUserId);
        return listPage(query, filter);
    }

    @Override
    public Optional<SysUser> getManagementDetail(String sysUserId, boolean full) {
        var filter = Wrappers.<SysUser>lambdaQuery().eq(SysUser::getSysUserId, sysUserId);
        if (full) {
            filter.select(SysUser.class, field -> !"sys_user_pwd".equals(field.getColumn()));
        } else {
            filter.select(SysUser::getSysUserId, SysUser::getSysUserCode, SysUser::getSysUserName,
                    SysUser::getEnabled, SysUser::getAvatarFileId, SysUser::getCreateTime);
        }
        return getOneOpt(filter);
    }

    @Override
    public Optional<String> getAvatarFileIdById(String sysUserId) {
        return getOneOpt(Wrappers.<SysUser>lambdaQuery()
                .select(SysUser::getAvatarFileId)
                .eq(SysUser::getSysUserId, sysUserId)).map(SysUser::getAvatarFileId);
    }

    @Override
    public boolean updateProfileById(SysUser sysUser, String sysUserName, @Nullable String sysUserMobile,
                                     @Nullable String sysUserEmail) {
        return updateFieldsById(sysUser, fields -> fields
                .set(SysUser::getSysUserName, sysUserName)
                .set(SysUser::getSysUserMobile, sysUserMobile)
                .set(SysUser::getSysUserEmail, sysUserEmail));
    }

    @Override
    public boolean updateAvatarById(SysUser sysUser, @Nullable String avatarFileId) {
        return updateFieldsById(sysUser, fields -> fields.set(SysUser::getAvatarFileId, avatarFileId));
    }

    @Override
    public void clearAvatarByFileId(String sysFileId) {
        // 先取主键，避免在没有头像索引的库中执行全表锁定更新。
        var ids = getBaseMapper().<String>selectObjs(Wrappers.<SysUser>lambdaQuery()
                .select(SysUser::getSysUserId)
                .eq(SysUser::getAvatarFileId, sysFileId));
        if (!ids.isEmpty()) {
            // 并发更换头像后，旧文件不再匹配。修改版本防止旧资料覆盖此次清除。
            update(Wrappers.<SysUser>lambdaUpdate()
                    .in(SysUser::getSysUserId, ids)
                    .eq(SysUser::getAvatarFileId, sysFileId)
                    .set(SysUser::getAvatarFileId, null)
                    .set(SysUser::getUpdateId, SecurityUtil.requireLoginUser().getSysUserId())
                    .set(SysUser::getUpdateTime, LocalDateTime.now())
                    .setIncrBy(SysUser::getVersion, 1));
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
    public boolean clearPasswordFailures(SysUser sysUser) {
        return updateLoginFailuresById(sysUser, 0, null, null);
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
