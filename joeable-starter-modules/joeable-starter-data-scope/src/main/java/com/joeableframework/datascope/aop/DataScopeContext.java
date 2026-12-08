package com.joeableframework.datascope.aop;

import com.joeableframework.datascope.annotation.DataScope;
import org.aopalliance.intercept.MethodInvocation;

public final class DataScopeContext {

    private final ThreadLocal<DataScope> currentScope = new ThreadLocal<>();

    public DataScope getCurrentScope() {
        return currentScope.get();
    }

    Object invokeWithScope(DataScope scope, MethodInvocation invocation) throws Throwable {
        DataScope previousScope = currentScope.get();
        currentScope.set(scope);
        try {
            return invocation.proceed();
        } finally {
            if (previousScope == null) {
                currentScope.remove();
            } else {
                currentScope.set(previousScope);
            }
        }
    }
}
