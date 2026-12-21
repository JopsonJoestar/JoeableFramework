package com.joeableframework.admin.modules.system.security;

import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.security.principal.LoginUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Component
@RequiredArgsConstructor
public class AdminUserDetailsLoader implements UserDetailsService {

    private final ISysUserService sysUserService;

    @Override
    public LoginUserDetails loadUserByUsername(String sysUserCode) {
        SysUser sysUser = sysUserService.getBySysUserCode(sysUserCode)
                .filter(account -> StringUtils.hasText(account.getSysUserPwd()))
                .orElseThrow(() -> new UsernameNotFoundException("Login credentials are unavailable"));
        LocalDateTime loginLockedUntil = sysUser.getLoginLockedUntil();
        boolean accountNonLocked = loginLockedUntil == null || !loginLockedUntil.isAfter(LocalDateTime.now(ZoneOffset.UTC));
        return LoginUserDetails.forPasswordAuthentication(sysUser.getSysUserId(), sysUser.getSysUserCode(),
                sysUser.getSysUserName(), sysUser.getSysUserPwd(), Boolean.TRUE.equals(sysUser.getEnabled()), accountNonLocked);
    }
}
