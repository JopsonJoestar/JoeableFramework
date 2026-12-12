package com.joeableframework.admin.modules.rights.service.impl;

import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserPageQuery;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.mybatisplus.service.CrudService;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class SysUserService extends CrudService<SysUserMapper, SysUser> implements ISysUserService {

    @Override
    public PageResult<SysUser> listPage(SysUserPageQuery query) {
        String sysUserCode = query.getSysUserCode();
        String sysUserName = query.getSysUserName();
        Boolean enabled = query.getEnabled();

        LambdaQueryWrapper<SysUser> condition = Wrappers.<SysUser>lambdaQuery()
                .eq(StringUtils.hasText(sysUserCode), SysUser::getSysUserCode, sysUserCode)
                .like(StrUtil.isNotBlank(sysUserName), SysUser::getSysUserName, sysUserName)
                .eq(enabled != null, SysUser::getEnabled, enabled)
                .orderByDesc(SysUser::getCreateTime, SysUser::getSysUserId);
        return listPage(query, condition);
    }

    @Override
    public boolean existsCode(String sysUserCode) {
        return exists(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getSysUserCode, sysUserCode));
    }

    @Override
    public Optional<SysUser> getBySysUserCode(String sysUserCode) {
        List<SysUser> matches = list(Wrappers.<SysUser>lambdaQuery()
                .select(SysUser::getSysUserId, SysUser::getSysUserCode, SysUser::getSysUserName,
                        SysUser::getSysUserPwd, SysUser::getEnabled, SysUser::getLoginFailCount,
                        SysUser::getLoginFailStart, SysUser::getLoginLockedUntil, SysUser::getVersion)
                .eq(SysUser::getSysUserCode, sysUserCode)
                .last("LIMIT 2"));
        // 并发创建可能留下同名账号，不能任选一个身份验密。
        return matches.size() == 1 ? Optional.of(matches.getFirst()) : Optional.empty();
    }

    @Override
    public boolean updateLoginFailuresById(SysUser user, int loginFailCount, @Nullable LocalDateTime loginFailStart,
                                          @Nullable LocalDateTime loginLockedUntil) {
        return updateFieldsById(user, fields -> fields
                .set(SysUser::getLoginFailCount, loginFailCount)
                .set(SysUser::getLoginFailStart, loginFailStart)
                .set(SysUser::getLoginLockedUntil, loginLockedUntil));
    }

    @Override
    public boolean updateLastLoginById(SysUser user, LocalDateTime lastLoginTime, String lastLoginIp) {
        return updateFieldsById(user, fields -> fields
                .set(SysUser::getLastLoginTime, lastLoginTime)
                .set(SysUser::getLastLoginIp, lastLoginIp));
    }

    @Override
    public boolean updateEnabledById(SysUser user, Boolean enabled) {
        return updateFieldsById(user, fields -> fields.set(SysUser::getEnabled, enabled));
    }

    @Override
    public boolean updatePwdHashById(SysUser user, String pwdHash) {
        return updateFieldsById(user, fields -> fields.set(SysUser::getSysUserPwd, pwdHash));
    }
}
