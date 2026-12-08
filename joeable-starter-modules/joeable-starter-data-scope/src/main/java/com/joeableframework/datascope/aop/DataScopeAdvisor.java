package com.joeableframework.datascope.aop;

import com.joeableframework.datascope.annotation.DataScope;
import org.aopalliance.intercept.MethodInterceptor;
import org.springframework.aop.support.AopUtils;
import org.springframework.aop.support.DefaultPointcutAdvisor;
import org.springframework.aop.support.StaticMethodMatcherPointcut;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.AnnotatedElementUtils;

import java.lang.reflect.Method;

public final class DataScopeAdvisor extends DefaultPointcutAdvisor {

    public DataScopeAdvisor(DataScopeContext context) {
        super(new StaticMethodMatcherPointcut() {
            @Override
            public boolean matches(Method method, Class<?> targetClass) {
                return method.getDeclaringClass() != Object.class && findRule(method, targetClass) != null;
            }
        }, (MethodInterceptor) invocation -> {
            Class<?> targetClass = AopUtils.getTargetClass(invocation.getThis());
            return context.invokeWithScope(findRule(invocation.getMethod(), targetClass), invocation);
        });
        setOrder(Ordered.HIGHEST_PRECEDENCE + 100);
    }

    private static DataScope findRule(Method method, Class<?> targetClass) {
        Method specificMethod = AopUtils.getMostSpecificMethod(method, targetClass);
        DataScope rule = AnnotatedElementUtils.findMergedAnnotation(specificMethod, DataScope.class);
        if (rule == null && !specificMethod.equals(method)) {
            rule = AnnotatedElementUtils.findMergedAnnotation(method, DataScope.class);
        }
        return rule != null ? rule : AnnotatedElementUtils.findMergedAnnotation(targetClass, DataScope.class);
    }
}
