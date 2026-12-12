package com.joeableframework.security.util;

import com.joeableframework.security.principal.LoginUserDetails;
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

    public static Optional<LoginUserDetails> getLoginUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (TRUST_RESOLVER.isAuthenticated(authentication)
                && authentication.getPrincipal() instanceof LoginUserDetails user && user.isSessionPrincipal()) {
            return Optional.of(user);
        }
        return Optional.empty();
    }

    public static LoginUserDetails requireLoginUser() {
        return getLoginUser().orElseThrow(
                () -> new AuthenticationCredentialsNotFoundException("An authenticated LoginUserDetails is required"));
    }
}
