package com.joeableframework.admin.modules.system.facade.impl;

import com.joeableframework.admin.common.constant.AdminLoginProperties;
import com.joeableframework.admin.modules.rights.convert.SysRightsConvert;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.system.domain.dto.param.LoginParam;
import com.joeableframework.admin.modules.system.domain.dto.result.LoginContextResult;
import com.joeableframework.admin.modules.system.domain.dto.result.LoginResult;
import com.joeableframework.admin.modules.system.domain.session.LoginTicket;
import com.joeableframework.admin.modules.system.facade.ILoginFacade;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class LoginFacade implements ILoginFacade {

    private static final int MAX_LOGIN_WRITE_ATTEMPTS = 5;
    private static final String INVALID_CREDENTIALS = "账号或密码错误，或账号当前不可登录";
    private static final String INVALID_TICKET = "登录票据无效或已过期，请重新登录";
    private static final String NO_LOGIN_RIGHTS = "暂无可用登录身份";

    private final AuthenticationManager loginAuthenticationManager;
    private final ISysUserService sysUserService;
    private final ISysRightsService sysRightsService;
    private final ISysResService sysResService;
    private final SysRightsConvert sysRightsConvert;
    private final LoginCredentialStore loginCredentialStore;
    private final AdminLoginProperties properties;

    public LoginFacade(@Qualifier("loginAuthenticationManager") AuthenticationManager loginAuthenticationManager,
                       ISysUserService sysUserService, ISysRightsService sysRightsService,
                       ISysResService sysResService, SysRightsConvert sysRightsConvert,
                       LoginCredentialStore loginCredentialStore, AdminLoginProperties properties) {
        this.loginAuthenticationManager = loginAuthenticationManager;
        this.sysUserService = sysUserService;
        this.sysRightsService = sysRightsService;
        this.sysResService = sysResService;
        this.sysRightsConvert = sysRightsConvert;
        this.loginCredentialStore = loginCredentialStore;
        this.properties = properties;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<LoginResult> doLogin(LoginParam param, String loginIp) {
        if (param.getLoginTicket() != null) {
            return confirmRights(param.getLoginTicket(), param.getSysRightsId(), loginIp);
        }

        String sysUserCode = param.getSysUserCode();
        for (int attempt = 0; attempt < MAX_LOGIN_WRITE_ATTEMPTS; attempt++) {
            // Use the version read before authentication to guard the subsequent write.
            SysUser sysUser = sysUserService.getBySysUserCode(sysUserCode).orElse(null);
            Authentication authentication;
            try {
                authentication = loginAuthenticationManager.authenticate(
                        UsernamePasswordAuthenticationToken.unauthenticated(sysUserCode, param.getSysUserPwd()));
            } catch (BadCredentialsException failure) {
                if (recordPasswordFailure(sysUser)) {
                    return R.fail(ResultCode.UNAUTHENTICATED, INVALID_CREDENTIALS);
                }
                continue;
            } catch (AccountStatusException failure) {
                return R.fail(ResultCode.UNAUTHENTICATED, INVALID_CREDENTIALS);
            }

            LoginUserDetails loginUser = (LoginUserDetails) authentication.getPrincipal();
            if (sysUser != null && loginUser.getSysUserId().equals(sysUser.getSysUserId())
                    && sysUserService.updateLoginFailuresById(sysUser, 0, null, null)) {
                return completePasswordLogin(sysUser, loginIp);
            }
        }
        return R.fail(ResultCode.RESOURCE_CONFLICT);
    }

    @Override
    public R<LoginContextResult> doGetContext() {
        LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
        return R.ok(new LoginContextResult(sysRightsConvert.toDetail(loginUser), loginUser.getPermissions(),
                sysResService.listWebsiteMenusBySysRoleId(loginUser.getSysRoleId(), loginUser.getSysRoleCode())));
    }

    @Override
    public R<Void> doLogout(@Nullable String accessToken) {
        return loginCredentialStore.revokeSession(accessToken) ? R.ok() : R.fail(ResultCode.UNAUTHENTICATED);
    }

    private R<LoginResult> completePasswordLogin(SysUser sysUser, String loginIp) {
        String sysUserId = sysUser.getSysUserId();
        List<SysRightsDetail> rights = sysRightsService.listBySysUserId(sysUserId);
        if (rights.isEmpty()) {
            return R.fail(ResultCode.FORBIDDEN, NO_LOGIN_RIGHTS);
        }
        if (rights.size() == 1) {
            if (!sysUserService.updateLastLoginById(sysUser, LocalDateTime.now(ZoneOffset.UTC), loginIp)) {
                return R.fail(ResultCode.RESOURCE_CONFLICT);
            }
            return issueSession(sysUserId, rights.getFirst().getSysRightsId());
        }
        Set<String> sysRightsIds = rights.stream().map(SysRightsDetail::getSysRightsId).collect(Collectors.toSet());
        String loginTicket = loginCredentialStore.issueTicket(sysUserId, sysRightsIds);
        return R.ok(LoginResult.selectRights(loginTicket, rights));
    }

    private R<LoginResult> confirmRights(String loginTicket, String sysRightsId, String loginIp) {
        LoginTicket ticket = loginCredentialStore.getTicket(loginTicket).orElse(null);
        if (ticket == null) {
            return R.fail(ResultCode.UNAUTHENTICATED, INVALID_TICKET);
        }
        String sysUserId = ticket.getSysUserId();
        SysUser sysUser = sysUserService.getOptById(sysUserId).orElse(null);
        if (!loginCredentialStore.consumeTicket(loginTicket) || sysUser == null || !Boolean.TRUE.equals(sysUser.getEnabled())) {
            return R.fail(ResultCode.UNAUTHENTICATED, INVALID_TICKET);
        }
        LocalDateTime loginLockedUntil = sysUser.getLoginLockedUntil();
        if (loginLockedUntil != null && loginLockedUntil.isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            return R.fail(ResultCode.UNAUTHENTICATED, INVALID_TICKET);
        }
        if (!ticket.getSysRightsIds().contains(sysRightsId)
                || sysRightsService.getBySysUserIdAndSysRightsId(sysUserId, sysRightsId).isEmpty()) {
            return R.fail(ResultCode.FORBIDDEN, NO_LOGIN_RIGHTS);
        }
        if (!sysUserService.updateLastLoginById(sysUser, LocalDateTime.now(ZoneOffset.UTC), loginIp)) {
            return R.fail(ResultCode.UNAUTHENTICATED, INVALID_TICKET);
        }
        return issueSession(sysUserId, sysRightsId);
    }

    private boolean recordPasswordFailure(@Nullable SysUser sysUser) {
        if (sysUser == null || !Boolean.TRUE.equals(sysUser.getEnabled()) || !StringUtils.hasText(sysUser.getSysUserPwd())) {
            return true;
        }
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime loginLockedUntil = sysUser.getLoginLockedUntil();
        if (loginLockedUntil != null && loginLockedUntil.isAfter(now)) {
            return true;
        }
        LocalDateTime start = sysUser.getLoginFailStart();
        boolean sameWindow = loginLockedUntil == null && start != null
                && start.plus(properties.getFailureWindow()).isAfter(now);
        int previousFailures = sameWindow ? Math.max(0, Objects.requireNonNullElse(sysUser.getLoginFailCount(), 0)) : 0;
        int threshold = properties.getFailureThreshold();
        int failureCount = (int) Math.min(previousFailures + 1L, threshold);
        LocalDateTime lockedUntil = failureCount >= threshold ? now.plus(properties.getLockDuration()) : null;
        return sysUserService.updateLoginFailuresById(sysUser, failureCount, sameWindow ? start : now, lockedUntil);
    }

    private R<LoginResult> issueSession(String sysUserId, String sysRightsId) {
        String accessToken = loginCredentialStore.issueSession(sysUserId, sysRightsId);
        return R.ok(LoginResult.authenticated(accessToken, properties.getSessionTtl().toSeconds()));
    }
}
