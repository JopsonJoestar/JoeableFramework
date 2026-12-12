package com.joeableframework.datascope.authorization;

import com.joeableframework.security.principal.LoginUserDetails;

import java.util.Set;

@FunctionalInterface
public interface DataScopeProvider {

    /** Resolves a scope for the authenticated user and statement. A null scope denies access. */
    DataScopeEnum resolve(String mappedStatementId, LoginUserDetails loginUser);

    /** Resolves the extra organization codes for this statement, defaulting to the authenticated user's codes. */
    default Set<String> resolveExtraOrgCodes(String mappedStatementId, LoginUserDetails loginUser) {
        return loginUser.getSysOrgCodes();
    }
}
