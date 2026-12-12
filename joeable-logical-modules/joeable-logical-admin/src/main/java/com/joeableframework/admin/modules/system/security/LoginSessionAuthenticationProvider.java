package com.joeableframework.admin.modules.system.security;

import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.service.ISysRightsExtraService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.system.session.LoginSessionStore;
import com.joeableframework.admin.modules.system.session.LoginSessionStore.LoginSession;
import com.joeableframework.admin.modules.system.session.LoginSessionUnavailableException;
import com.joeableframework.security.principal.LoginUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;

@RequiredArgsConstructor
public class LoginSessionAuthenticationProvider implements AuthenticationProvider {

    private final LoginSessionStore loginSessionStore;
    private final ISysRightsService sysRightsService;
    private final ISysRightsExtraService sysRightsExtraService;
    private final ISysResService sysResService;

    @Override
    public Authentication authenticate(Authentication authentication) {
        String token = ((BearerTokenAuthenticationToken) authentication).getToken();
        LoginSession session;
        try {
            session = loginSessionStore.getSession(token)
                    .orElseThrow(() -> new InvalidBearerTokenException("登录会话无效或已过期"));
        } catch (LoginSessionUnavailableException failure) {
            throw new AuthenticationServiceException("登录会话暂不可用", failure);
        }

        SysRightsDetail rights = sysRightsService.getBySysUserIdAndSysRightsId(
                        session.getSysUserId(), session.getSysRightsId())
                .orElseThrow(() -> new InvalidBearerTokenException("登录身份已失效"));
        LoginUserDetails user = LoginUserDetails.forSession(
                rights.getSysUserId(), rights.getSysUserCode(), rights.getSysUserName(), rights.getSysRightsId(),
                rights.getSysOrgId(), rights.getSysOrgCode(), rights.getSysOrgName(),
                sysRightsExtraService.listOrgCodesBySysRightsId(rights.getSysRightsId()),
                rights.getSysRoleId(), rights.getSysRoleCode(), rights.getSysRoleName(),
                sysResService.listPermissionsBySysRoleId(rights.getSysRoleId(), rights.getSysRoleCode()));
        return new PreAuthenticatedAuthenticationToken(user, null, user.getAuthorities());
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return BearerTokenAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
