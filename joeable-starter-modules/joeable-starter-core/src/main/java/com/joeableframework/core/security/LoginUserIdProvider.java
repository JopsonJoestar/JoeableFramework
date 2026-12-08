package com.joeableframework.core.security;

import java.util.Optional;

@FunctionalInterface
public interface LoginUserIdProvider {

    /** Returns the authenticated login user's ID, or empty when no user is logged in. */
    Optional<String> getLoginUserId();
}
