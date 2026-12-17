package com.joeableframework.admin.modules.system.security;

import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.service.ISysRightsExtraService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.system.domain.session.LoginSession;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore;
import com.joeableframework.core.exception.ServiceUnavailableException;
import com.joeableframework.security.principal.LoginUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;

@RequiredArgsConstructor
public class BearerTokenAuthenticationProvider implements AuthenticationProvider {

    private final LoginCredentialStore loginCredentialStore;
    private final ISysRightsService sysRightsService;
    private final ISysRightsExtraService sysRightsExtraService;
    private final ISysResService sysResService;

    @Override
    public Authentication authenticate(Authentication authentication) {
        String token = ((BearerTokenAuthenticationToken) authentication).getToken();
        LoginSession session;
        try {
            session = loginCredentialStore.getSession(token)
                    .orElseThrow(() -> new InvalidBearerTokenException("登录会话无效或已过期"));
        } catch (ServiceUnavailableException failure) {
            throw new AuthenticationServiceException("登录会话暂不可用", failure);
        }

        SysRightsDetail sysRights = sysRightsService.getBySysUserIdAndSysRightsId(
                        session.getSysUserId(), session.getSysRightsId())
                .orElseThrow(() -> new InvalidBearerTokenException("登录身份已失效"));
        LoginUserDetails loginUser = LoginUserDetails.forSession(
                sysRights.getSysUserId(), sysRights.getSysUserCode(), sysRights.getSysUserName(), sysRights.getSysRightsId(),
                sysRights.getSysOrgId(), sysRights.getSysOrgCode(), sysRights.getSysOrgName(),
                sysRightsExtraService.listOrgCodesBySysRightsId(sysRights.getSysRightsId()),
                sysRights.getSysRoleId(), sysRights.getSysRoleCode(), sysRights.getSysRoleName(),
                sysResService.listPermissionsBySysRoleId(sysRights.getSysRoleId(), sysRights.getSysRoleCode()),
                sysRights.getDataScopeCode());
        return new PreAuthenticatedAuthenticationToken(loginUser, null, loginUser.getAuthorities());
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return BearerTokenAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
