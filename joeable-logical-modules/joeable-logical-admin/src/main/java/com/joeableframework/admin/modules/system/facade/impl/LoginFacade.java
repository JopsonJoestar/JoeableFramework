package com.joeableframework.admin.modules.system.facade.impl;

import com.joeableframework.admin.common.constant.AdminLoginProperties;
import com.joeableframework.admin.common.enums.LoginReasonEnum;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.modules.rights.convert.SysRightsConvert;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.ISysRoleAuthService;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.system.convert.LoginAuditConvert;
import com.joeableframework.admin.modules.system.domain.audit.LoginAuditContext;
import com.joeableframework.admin.modules.system.domain.dto.param.LoginParam;
import com.joeableframework.admin.modules.system.domain.dto.result.LoginContextResult;
import com.joeableframework.admin.modules.system.domain.dto.result.LoginResult;
import com.joeableframework.admin.modules.system.domain.session.LoginTicket;
import com.joeableframework.admin.modules.system.facade.ILoginFacade;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.security.constant.SecurityConstant;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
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

@Slf4j
@Service
public class LoginFacade implements ILoginFacade {

    private static final int MAX_LOGIN_WRITE_ATTEMPTS = 5;
    private static final String INVALID_CREDENTIALS = "用户代码或密码错误，或账号当前不可登录";
    private static final String INVALID_TICKET = "登录票据无效或已过期，请重新登录";
    private static final String NO_LOGIN_RIGHTS = "暂无可用登录身份";

    private final AuthenticationManager loginAuthenticationManager;
    private final LoginAuditConvert loginAuditConvert;
    private final ISysUserService sysUserService;
    private final ISysRightsService sysRightsService;
    private final ISysResService sysResService;
    private final ISysRoleAuthService sysRoleAuthService;
    private final SysRightsConvert sysRightsConvert;
    private final LoginCredentialStore loginCredentialStore;
    private final AdminLoginProperties properties;

    public LoginFacade(@Qualifier("loginAuthenticationManager") AuthenticationManager loginAuthenticationManager,
                       ISysUserService sysUserService, ISysRightsService sysRightsService,
                       ISysResService sysResService, ISysRoleAuthService sysRoleAuthService, SysRightsConvert sysRightsConvert,
                       LoginCredentialStore loginCredentialStore, AdminLoginProperties properties,
                       LoginAuditConvert loginAuditConvert) {
        this.loginAuditConvert = loginAuditConvert;
        this.loginAuthenticationManager = loginAuthenticationManager;
        this.sysUserService = sysUserService;
        this.sysRightsService = sysRightsService;
        this.sysResService = sysResService;
        this.sysRoleAuthService = sysRoleAuthService;
        this.sysRightsConvert = sysRightsConvert;
        this.loginCredentialStore = loginCredentialStore;
        this.properties = properties;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<LoginResult> doLogin(LoginParam param, LoginAuditContext audit) {
        if (param.getLoginTicket() != null) {
            return confirmRights(param.getLoginTicket(), param.getSysRightsId(), audit);
        }

        String sysUserCode = param.getSysUserCode();
        for (int attempt = 0; attempt < MAX_LOGIN_WRITE_ATTEMPTS; attempt++) {
            // Use the version read before authentication to guard the subsequent write.
            SysUser sysUser = sysUserService.getBySysUserCode(sysUserCode).orElse(null);
            audit.setSysUserId(sysUser == null ? null : sysUser.getSysUserId());
            audit.setSysUserName(sysUser == null ? null : sysUser.getSysUserName());
            Authentication authentication;
            try {
                authentication = loginAuthenticationManager.authenticate(
                        UsernamePasswordAuthenticationToken.unauthenticated(sysUserCode, param.getSysUserPwd()));
            } catch (BadCredentialsException failure) {
                if (recordPasswordFailure(sysUser)) {
                    audit.setReason(sysUser == null ? LoginReasonEnum.ACCOUNT_NOT_FOUND : LoginReasonEnum.INVALID_PASSWORD);
                    return R.fail(ResultCode.UNAUTHENTICATED, INVALID_CREDENTIALS);
                }
                continue;
            } catch (AccountStatusException failure) {
                audit.setReason(failure instanceof LockedException
                        ? LoginReasonEnum.ACCOUNT_LOCKED : LoginReasonEnum.ACCOUNT_DISABLED);
                return R.fail(ResultCode.UNAUTHENTICATED, INVALID_CREDENTIALS);
            }

            LoginUserDetails loginUser = (LoginUserDetails) authentication.getPrincipal();
            if (sysUser != null && loginUser.getSysUserId().equals(sysUser.getSysUserId())
                    && sysUserService.clearPasswordFailures(sysUser)) {
                return completePasswordLogin(sysUser, audit);
            }
        }
        return R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    public boolean recordPasswordFailure(@Nullable SysUser sysUser) {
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

    @Override
    public R<LoginContextResult> doGetContext() {
        LoginUserDetails loginUser = SecurityUtil.requireLoginUser();
        boolean administrator = SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode());
        Set<String> grantedIds = administrator ? Set.of()
                : sysRoleAuthService.listSysResIdsBySysRoleId(loginUser.getSysRoleId());
        return R.ok(new LoginContextResult(sysRightsConvert.toDetail(loginUser),
                sysUserService.getAvatarFileIdById(loginUser.getSysUserId()).orElse(null), loginUser.getPermissions(),
                sysResService.listMenusByRootId(SysResTreeEnum.SYS_RES_WEB_TREE.getId(), administrator, grantedIds)));
    }

    @Override
    public R<Void> doLogout(@Nullable String accessToken, LoginAuditContext audit) {
        var revoked = loginCredentialStore.revokeSession(accessToken);
        if (!revoked.accepted()) {
            return R.fail(ResultCode.UNAUTHENTICATED);
        }
        var session = revoked.session();
        if (session != null) {
            audit.setReason(LoginReasonEnum.SIGNED_OUT);
            audit.setSysUserId(session.getSysUserId());
            audit.setSysRightsId(session.getSysRightsId());
            try {
                sysRightsService.getBySysUserIdAndSysRightsId(session.getSysUserId(), session.getSysRightsId())
                        .ifPresent(rights -> loginAuditConvert.captureRights(rights, audit));
            } catch (RuntimeException failure) {
                // 会话已撤销，查询失败时保留会话中的两个 ID。
                log.warn("Failed to enrich sign-out identity ({})", failure.getClass().getName());
            }
        }
        return R.ok();
    }

    private R<LoginResult> completePasswordLogin(SysUser sysUser, LoginAuditContext audit) {
        String sysUserId = sysUser.getSysUserId();
        List<SysRightsDetail> rights = sysRightsService.listBySysUserId(sysUserId);
        if (rights.isEmpty()) {
            audit.setReason(LoginReasonEnum.NO_RIGHTS);
            return R.fail(ResultCode.FORBIDDEN, NO_LOGIN_RIGHTS);
        }
        if (rights.size() == 1) {
            loginAuditConvert.captureRights(rights.getFirst(), audit);
            if (!sysUserService.updateLastLoginById(sysUser, LocalDateTime.now(ZoneOffset.UTC), audit.getLoginIp())) {
                return R.fail(ResultCode.VERSION_CONFLICT);
            }
            return issueSession(sysUserId, rights.getFirst().getSysRightsId());
        }
        Set<String> sysRightsIds = rights.stream().map(SysRightsDetail::getSysRightsId).collect(Collectors.toSet());
        String loginTicket = loginCredentialStore.issueTicket(sysUserId, sysRightsIds);
        return R.ok(LoginResult.selectRights(loginTicket, rights));
    }

    private R<LoginResult> confirmRights(String loginTicket, String sysRightsId, LoginAuditContext audit) {
        LoginTicket ticket = loginCredentialStore.getTicket(loginTicket).orElse(null);
        if (ticket == null) {
            audit.setReason(LoginReasonEnum.INVALID_TICKET);
            return R.fail(ResultCode.UNAUTHENTICATED, INVALID_TICKET);
        }
        String sysUserId = ticket.getSysUserId();
        SysUser sysUser = sysUserService.getOptById(sysUserId).orElse(null);
        audit.setSysUserId(sysUserId);
        if (sysUser != null) {
            audit.setSysUserCode(sysUser.getSysUserCode());
            audit.setSysUserName(sysUser.getSysUserName());
        }
        if (!loginCredentialStore.consumeTicket(loginTicket)) {
            audit.setReason(LoginReasonEnum.INVALID_TICKET);
            return R.fail(ResultCode.UNAUTHENTICATED, INVALID_TICKET);
        }
        if (sysUser == null || !Boolean.TRUE.equals(sysUser.getEnabled())) {
            audit.setReason(sysUser == null ? LoginReasonEnum.ACCOUNT_NOT_FOUND : LoginReasonEnum.ACCOUNT_DISABLED);
            return R.fail(ResultCode.UNAUTHENTICATED, INVALID_TICKET);
        }
        LocalDateTime loginLockedUntil = sysUser.getLoginLockedUntil();
        if (loginLockedUntil != null && loginLockedUntil.isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            audit.setReason(LoginReasonEnum.ACCOUNT_LOCKED);
            return R.fail(ResultCode.UNAUTHENTICATED, INVALID_TICKET);
        }
        var rights = ticket.getSysRightsIds().contains(sysRightsId)
                ? sysRightsService.getBySysUserIdAndSysRightsId(sysUserId, sysRightsId).orElse(null) : null;
        if (rights == null) {
            audit.setReason(LoginReasonEnum.INVALID_RIGHTS);
            return R.fail(ResultCode.FORBIDDEN, NO_LOGIN_RIGHTS);
        }
        loginAuditConvert.captureRights(rights, audit);
        if (!sysUserService.updateLastLoginById(sysUser, LocalDateTime.now(ZoneOffset.UTC), audit.getLoginIp())) {
            audit.setReason(LoginReasonEnum.VERSION_CONFLICT);
            return R.fail(ResultCode.UNAUTHENTICATED, INVALID_TICKET);
        }
        return issueSession(sysUserId, sysRightsId);
    }

    private R<LoginResult> issueSession(String sysUserId, String sysRightsId) {
        String accessToken = loginCredentialStore.issueSession(sysUserId, sysRightsId);
        return R.ok(LoginResult.authenticated(accessToken, properties.getSessionTtl().toSeconds()));
    }
}
