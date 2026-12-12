package com.joeableframework.admin.modules.system.security;

import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.security.principal.LoginUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@RequiredArgsConstructor
public class LoginUserDetailsService implements UserDetailsService {

    private final ISysUserService sysUserService;

    @Override
    public LoginUserDetails loadUserByUsername(String sysUserCode) {
        SysUser user = sysUserService.getBySysUserCode(sysUserCode)
                .filter(account -> StringUtils.hasText(account.getSysUserPwd()))
                .orElseThrow(() -> new UsernameNotFoundException("Login credentials are unavailable"));
        LocalDateTime loginLockedUntil = user.getLoginLockedUntil();
        boolean accountNonLocked = loginLockedUntil == null || !loginLockedUntil.isAfter(LocalDateTime.now(ZoneOffset.UTC));
        return LoginUserDetails.forPasswordAuthentication(user.getSysUserId(), user.getSysUserCode(),
                user.getSysUserName(), user.getSysUserPwd(), Boolean.TRUE.equals(user.getEnabled()), accountNonLocked);
    }
}
