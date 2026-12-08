package com.joeableframework.datascope.authorization;

@FunctionalInterface
public interface DataScopeProvider {

    /** Resolves one scope for a MyBatis statement. A null grant denies access. */
    DataScopeGrant resolve(String mappedStatementId);
}
