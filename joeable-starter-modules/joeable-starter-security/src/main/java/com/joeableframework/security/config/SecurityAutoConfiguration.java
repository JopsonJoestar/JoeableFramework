package com.joeableframework.security.config;

import com.joeableframework.core.security.LoginUserIdProvider;
import com.joeableframework.security.authorization.MethodAuthorizationManager;
import com.joeableframework.security.handler.SecurityErrorHandler;
import com.joeableframework.security.handler.SecurityExceptionHandler;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;
import org.springframework.security.authorization.method.AuthorizationManagerBeforeMethodInterceptor;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import tools.jackson.databind.json.JsonMapper;

@AutoConfiguration("joeableSecurityAutoConfiguration")
@EnableMethodSecurity
public class SecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(LoginUserIdProvider.class)
    LoginUserIdProvider joeableLoginUserIdProvider() {
        return () -> SecurityUtil.getLoginUser().map(LoginUserDetails::getSysUserId);
    }

    @Bean
    @ConditionalOnMissingBean(PasswordEncoder.class)
    PasswordEncoder joeablePasswordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    static AuthorizationManagerBeforeMethodInterceptor joeableMethodAuthorizationInterceptor() {
        return MethodAuthorizationManager.interceptor();
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    @ConditionalOnClass({AuthenticationEntryPoint.class, AccessDeniedHandler.class, HttpServletRequest.class})
    static class ServletSecurityConfiguration {

        @Bean
        SecurityErrorHandler joeableSecurityErrorHandler(JsonMapper mapper) {
            return new SecurityErrorHandler(mapper);
        }

        @Bean
        SecurityExceptionHandler joeableSecurityExceptionHandler(SecurityErrorHandler errors) {
            return new SecurityExceptionHandler(errors);
        }
    }
}
