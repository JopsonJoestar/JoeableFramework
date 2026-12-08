package com.joeableframework.security.util;

import com.joeableframework.security.principal.LoginUser;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AuthenticationTrustResolver;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

public final class SecurityUtil {

    private static final AuthenticationTrustResolver TRUST_RESOLVER = new AuthenticationTrustResolverImpl();

    private SecurityUtil() {
    }

    public static Optional<LoginUser> getLoginUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (TRUST_RESOLVER.isAuthenticated(authentication) && authentication.getPrincipal() instanceof LoginUser user) {
            return Optional.of(user);
        }
        return Optional.empty();
    }

    public static LoginUser requireLoginUser() {
        return getLoginUser().orElseThrow(
                () -> new AuthenticationCredentialsNotFoundException("An authenticated LoginUser is required"));
    }
}
