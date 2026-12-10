package com.joeableframework.business.admin.modules.rights.facade.impl;

import com.joeableframework.business.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserChangeEnabledParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserCreateParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserPageQuery;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserResetPwdParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.param.SysUserUpdateParam;
import com.joeableframework.business.admin.modules.rights.domain.dto.result.SysUserDetail;
import com.joeableframework.business.admin.modules.rights.domain.dto.result.SysUserRow;
import com.joeableframework.business.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.business.admin.modules.rights.facade.ISysUserFacade;
import com.joeableframework.business.admin.modules.rights.service.ISysUserService;
import com.joeableframework.business.admin.modules.rights.support.SysUserAccountLock;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class SysUserFacade implements ISysUserFacade {

    private static final String INVALID_PWD_MESSAGE = "密码至少 15 个字符且 UTF-8 编码最多 72 字节";
    private static final String INVALID_VERSION_MESSAGE = "记录版本无效，请检查数据";

    private final ISysUserService sysUserService;
    private final SysUserConvert sysUserConvert;
    private final SysUserAccountLock accountLock;
    private final PasswordEncoder passwordEncoder;

    @Override
    public PageResult<SysUserRow> doPageGrid(SysUserPageQuery query) {
        PageResult<SysUser> users = sysUserService.listPage(query);
        return new PageResult<>(users.getItems().stream().map(sysUserConvert::toRow).toList(), users.getTotal());
    }

    @Override
    public @Nullable SysUserDetail doGetById(String sysUserId) {
        return sysUserService.getOptById(sysUserId)
                .map(sysUserConvert::toDetail)
                .orElse(null);
    }

    @Override
    @Transactional
    public R<String> doCreate(SysUserCreateParam param) {
        String rawPwd = param.getSysUserPwd();
        if (!isValidPwd(rawPwd)) {
            return R.fail(ResultCode.INVALID_ARGUMENT.getCode(), INVALID_PWD_MESSAGE);
        }
        SysUser user = sysUserConvert.toEntity(param);
        String pwdHash = passwordEncoder.encode(rawPwd);

        accountLock.acquire();
        if (sysUserService.existsCode(user.getSysUserCode())) {
            return R.fail(ResultCode.RESOURCE_CONFLICT.getCode(), "登录账号已存在");
        }

        user.setSysUserPwd(pwdHash);
        if (!sysUserService.save(user)) {
            return R.fail(ResultCode.INTERNAL_ERROR);
        }
        return R.ok(user.getSysUserId());
    }

    @Override
    @Transactional
    public R<String> doUpdateById(SysUserUpdateParam param) {
        SysUser user = sysUserService.getOptById(param.getSysUserId()).orElse(null);
        if (user == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        if (user.getVersion() == null) {
            return R.fail(ResultCode.RESOURCE_CONFLICT.getCode(), INVALID_VERSION_MESSAGE);
        }
        sysUserConvert.toEntity(param, user);
        if (!sysUserService.updateEntityById(user)) {
            return R.fail(ResultCode.RESOURCE_CONFLICT.getCode(), "用户状态已变化，请刷新后重试");
        }
        return R.ok(user.getSysUserId());
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(SysUserChangeEnabledParam param) {
        SysUser user = sysUserService.getOptById(param.getSysUserId()).orElse(null);
        if (user == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        if (user.getVersion() == null) {
            return R.fail(ResultCode.RESOURCE_CONFLICT.getCode(), INVALID_VERSION_MESSAGE);
        }
        Boolean enabled = param.getEnabled();
        if (!sysUserService.updateEnabledById(user, enabled)) {
            return R.fail(ResultCode.RESOURCE_CONFLICT.getCode(), "用户状态已变化，请刷新后重试");
        }
        return R.ok(enabled);
    }

    @Override
    @Transactional
    public R<Void> doResetPwd(SysUserResetPwdParam param) {
        SysUser user = sysUserService.getOptById(param.getSysUserId()).orElse(null);
        if (user == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        String rawPwd = param.getSysUserPwd();
        if (!isValidPwd(rawPwd)) {
            return R.fail(ResultCode.INVALID_ARGUMENT.getCode(), INVALID_PWD_MESSAGE);
        }
        if (user.getVersion() == null) {
            return R.fail(ResultCode.RESOURCE_CONFLICT.getCode(), INVALID_VERSION_MESSAGE);
        }
        String pwdHash = passwordEncoder.encode(rawPwd);
        if (!sysUserService.updatePwdHashById(user, pwdHash)) {
            return R.fail(ResultCode.RESOURCE_CONFLICT.getCode(), "用户状态已变化，请刷新后重试");
        }
        return R.ok();
    }

    @Override
    @Transactional
    public R<Void> doDeleteById(String sysUserId) {
        accountLock.acquire();
        if (!sysUserService.deleteById(sysUserId)) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        return R.ok();
    }

    private static boolean isValidPwd(String rawPwd) {
        return StringUtils.hasText(rawPwd) && rawPwd.codePointCount(0, rawPwd.length()) >= 15
                && rawPwd.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
