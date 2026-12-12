package com.joeableframework.security.authorization;

import com.joeableframework.security.annotation.HasAnyPermission;
import com.joeableframework.security.annotation.HasAnyRole;
import com.joeableframework.security.annotation.HasPermission;
import com.joeableframework.security.annotation.HasRole;
import com.joeableframework.security.annotation.IsAuthenticated;
import com.joeableframework.security.constant.SecurityConstant;
import com.joeableframework.security.principal.LoginUserDetails;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.aop.support.AopUtils;
import org.springframework.aop.support.StaticMethodMatcherPointcut;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.authentication.AuthenticationTrustResolver;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.method.AuthorizationInterceptorsOrder;
import org.springframework.security.authorization.method.AuthorizationManagerBeforeMethodInterceptor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public final class MethodAuthorizationManager implements AuthorizationManager<MethodInvocation> {

    private static final AuthenticationTrustResolver TRUST_RESOLVER = new AuthenticationTrustResolverImpl();

    public static AuthorizationManagerBeforeMethodInterceptor interceptor() {
        StaticMethodMatcherPointcut pointcut = new StaticMethodMatcherPointcut() {
            @Override
            public boolean matches(Method method, Class<?> targetClass) {
                return method.getDeclaringClass() != Object.class && MethodRules.resolve(method, targetClass).isProtected();
            }
        };
        var interceptor = new AuthorizationManagerBeforeMethodInterceptor(pointcut, new MethodAuthorizationManager());
        interceptor.setOrder(AuthorizationInterceptorsOrder.PRE_AUTHORIZE.getOrder() + 1);
        return interceptor;
    }

    @Override
    public AuthorizationDecision authorize(Supplier<? extends Authentication> authentication, MethodInvocation invocation) {
        Authentication current = authentication.get();
        if (!TRUST_RESOLVER.isAuthenticated(current)
                || !(current.getPrincipal() instanceof LoginUserDetails user) || !user.isSessionPrincipal()) {
            throw new InsufficientAuthenticationException("An authenticated LoginUserDetails is required");
        }

        Method method = invocation.getMethod();
        Class<?> targetClass = invocation.getThis() == null
                ? method.getDeclaringClass()
                : AopUtils.getTargetClass(invocation.getThis());
        MethodRules rules = MethodRules.resolve(method, targetClass);
        Set<String> authorities = current.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        return new AuthorizationDecision(rules.isProtected()
                && (rules.getPermission() == null || hasAnyPermission(authorities, rules.getPermission().value()))
                && (rules.getAnyPermission() == null || hasAnyPermission(authorities, rules.getAnyPermission().value()))
                && (rules.getRole() == null || hasAnyRole(authorities, rules.getRole().value()))
                && (rules.getAnyRole() == null || hasAnyRole(authorities, rules.getAnyRole().value())));
    }

    private static boolean hasAnyPermission(Set<String> authorities, String... permissions) {
        return validCandidates(permissions)
                && (authorities.contains(SecurityConstant.ROLE_PREFIX + SecurityConstant.ADMINISTRATOR)
                    || Arrays.stream(permissions).anyMatch(authorities::contains));
    }

    private static boolean hasAnyRole(Set<String> authorities, String... roles) {
        return validCandidates(roles)
                && Arrays.stream(roles).map(role -> SecurityConstant.ROLE_PREFIX + role).anyMatch(authorities::contains);
    }

    private static boolean validCandidates(String[] candidates) {
        return candidates.length > 0
                && Arrays.stream(candidates)
                        .noneMatch(value -> value.isBlank() || value.startsWith(SecurityConstant.ROLE_PREFIX));
    }

    @Value
    @Schema(description = "解析后的方法鉴权规则")
    private static class MethodRules {

        @Schema(description = "方法要求的权限")
        HasPermission permission;

        @Schema(description = "方法要求的任一权限")
        HasAnyPermission anyPermission;

        @Schema(description = "方法要求的角色")
        HasRole role;

        @Schema(description = "方法要求的任一角色")
        HasAnyRole anyRole;

        @Schema(description = "方法的登录要求")
        IsAuthenticated authenticated;

        private static MethodRules resolve(Method method, Class<?> targetClass) {
            Method specificMethod = AopUtils.getMostSpecificMethod(method, targetClass);
            return new MethodRules(find(HasPermission.class, specificMethod, method, targetClass),
                    find(HasAnyPermission.class, specificMethod, method, targetClass),
                    find(HasRole.class, specificMethod, method, targetClass),
                    find(HasAnyRole.class, specificMethod, method, targetClass),
                    find(IsAuthenticated.class, specificMethod, method, targetClass));
        }

        private static <A extends Annotation> A find(Class<A> annotationType, Method specificMethod,
                                                     Method originalMethod, Class<?> targetClass) {
            A annotation = AnnotatedElementUtils.findMergedAnnotation(specificMethod, annotationType);
            if (annotation == null && !specificMethod.equals(originalMethod)) {
                annotation = AnnotatedElementUtils.findMergedAnnotation(originalMethod, annotationType);
            }
            return annotation != null ? annotation : AnnotatedElementUtils.findMergedAnnotation(targetClass, annotationType);
        }

        private boolean isProtected() {
            return permission != null || anyPermission != null || role != null || anyRole != null || authenticated != null;
        }
    }
}
