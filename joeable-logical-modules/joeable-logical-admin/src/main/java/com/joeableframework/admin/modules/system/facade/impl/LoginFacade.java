package com.joeableframework.admin.modules.system.facade.impl;

import com.joeableframework.admin.common.constant.AdminLoginProperties;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.system.domain.dto.param.LoginParam;
import com.joeableframework.admin.modules.system.domain.dto.result.LoginResult;
import com.joeableframework.admin.modules.system.facade.ILoginFacade;
import com.joeableframework.admin.modules.system.session.LoginSessionStore;
import com.joeableframework.admin.modules.system.session.LoginSessionStore.LoginTicket;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.security.principal.LoginUserDetails;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class LoginFacade implements ILoginFacade {

    private static final int MAX_LOGIN_WRITE_ATTEMPTS = 5;
    private static final String INVALID_CREDENTIALS = "账号或密码错误，或账号当前不可登录";
    private static final String INVALID_TICKET = "登录票据无效或已过期，请重新登录";
    private static final String NO_LOGIN_RIGHTS = "暂无可用登录身份";

    private final AuthenticationManager loginAuthenticationManager;
    private final ISysUserService sysUserService;
    private final ISysRightsService sysRightsService;
    private final LoginSessionStore loginSessionStore;
    private final AdminLoginProperties properties;

    public LoginFacade(@Qualifier("loginAuthenticationManager") AuthenticationManager loginAuthenticationManager,
                       ISysUserService sysUserService, ISysRightsService sysRightsService,
                       LoginSessionStore loginSessionStore, AdminLoginProperties properties) {
        this.loginAuthenticationManager = loginAuthenticationManager;
        this.sysUserService = sysUserService;
        this.sysRightsService = sysRightsService;
        this.loginSessionStore = loginSessionStore;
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
            SysUser user = sysUserService.getBySysUserCode(sysUserCode).orElse(null);
            Authentication authentication;
            try {
                authentication = loginAuthenticationManager.authenticate(
                        UsernamePasswordAuthenticationToken.unauthenticated(sysUserCode, param.getSysUserPwd()));
            } catch (BadCredentialsException failure) {
                if (recordPasswordFailure(user)) {
                    return R.fail(ResultCode.UNAUTHENTICATED, INVALID_CREDENTIALS);
                }
                continue;
            } catch (AccountStatusException failure) {
                return R.fail(ResultCode.UNAUTHENTICATED, INVALID_CREDENTIALS);
            }

            LoginUserDetails authenticatedUser = (LoginUserDetails) authentication.getPrincipal();
            if (user != null && authenticatedUser.getSysUserId().equals(user.getSysUserId())
                    && sysUserService.updateLoginFailuresById(user, 0, null, null)) {
                return completePasswordLogin(user, loginIp);
            }
        }
        return R.fail(ResultCode.RESOURCE_CONFLICT);
    }

    @Override
    public R<Void> doLogout(@Nullable String accessToken) {
        return loginSessionStore.revokeSession(accessToken) ? R.ok() : R.fail(ResultCode.UNAUTHENTICATED);
    }

    private R<LoginResult> completePasswordLogin(SysUser user, String loginIp) {
        String sysUserId = user.getSysUserId();
        List<SysRightsDetail> rights = sysRightsService.listBySysUserId(sysUserId);
        if (rights.isEmpty()) {
            return R.fail(ResultCode.FORBIDDEN, NO_LOGIN_RIGHTS);
        }
        if (rights.size() == 1) {
            if (!sysUserService.updateLastLoginById(user, LocalDateTime.now(ZoneOffset.UTC), loginIp)) {
                return R.fail(ResultCode.RESOURCE_CONFLICT);
            }
            return issueSession(sysUserId, rights.getFirst().getSysRightsId());
        }
        Set<String> sysRightsIds = rights.stream().map(SysRightsDetail::getSysRightsId).collect(Collectors.toSet());
        String loginTicket = loginSessionStore.issueTicket(sysUserId, sysRightsIds);
        return R.ok(LoginResult.selectRights(loginTicket, rights));
    }

    private R<LoginResult> confirmRights(String loginTicket, String sysRightsId, String loginIp) {
        LoginTicket ticket = loginSessionStore.getTicket(loginTicket).orElse(null);
        if (ticket == null) {
            return R.fail(ResultCode.UNAUTHENTICATED, INVALID_TICKET);
        }
        String sysUserId = ticket.getSysUserId();
        SysUser user = sysUserService.getOptById(sysUserId).orElse(null);
        if (!loginSessionStore.consumeTicket(loginTicket) || user == null || !Boolean.TRUE.equals(user.getEnabled())) {
            return R.fail(ResultCode.UNAUTHENTICATED, INVALID_TICKET);
        }
        LocalDateTime loginLockedUntil = user.getLoginLockedUntil();
        if (loginLockedUntil != null && loginLockedUntil.isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            return R.fail(ResultCode.UNAUTHENTICATED, INVALID_TICKET);
        }
        if (!ticket.getSysRightsIds().contains(sysRightsId)
                || sysRightsService.getBySysUserIdAndSysRightsId(sysUserId, sysRightsId).isEmpty()) {
            return R.fail(ResultCode.FORBIDDEN, NO_LOGIN_RIGHTS);
        }
        if (!sysUserService.updateLastLoginById(user, LocalDateTime.now(ZoneOffset.UTC), loginIp)) {
            return R.fail(ResultCode.UNAUTHENTICATED, INVALID_TICKET);
        }
        return issueSession(sysUserId, sysRightsId);
    }

    private boolean recordPasswordFailure(@Nullable SysUser user) {
        if (user == null || !Boolean.TRUE.equals(user.getEnabled()) || !StringUtils.hasText(user.getSysUserPwd())) {
            return true;
        }
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime loginLockedUntil = user.getLoginLockedUntil();
        if (loginLockedUntil != null && loginLockedUntil.isAfter(now)) {
            return true;
        }
        LocalDateTime start = user.getLoginFailStart();
        boolean sameWindow = loginLockedUntil == null && start != null
                && start.plus(properties.getFailureWindow()).isAfter(now);
        int previousFailures = sameWindow ? Math.max(0, Objects.requireNonNullElse(user.getLoginFailCount(), 0)) : 0;
        int threshold = properties.getFailureThreshold();
        int failureCount = (int) Math.min(previousFailures + 1L, threshold);
        LocalDateTime lockedUntil = failureCount >= threshold ? now.plus(properties.getLockDuration()) : null;
        return sysUserService.updateLoginFailuresById(user, failureCount, sameWindow ? start : now, lockedUntil);
    }

    private R<LoginResult> issueSession(String sysUserId, String sysRightsId) {
        String accessToken = loginSessionStore.issueSession(sysUserId, sysRightsId);
        return R.ok(LoginResult.authenticated(accessToken, properties.getSessionTtl().toSeconds()));
    }
}
