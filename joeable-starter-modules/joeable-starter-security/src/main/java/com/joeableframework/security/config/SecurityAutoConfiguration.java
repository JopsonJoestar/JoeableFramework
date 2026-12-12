package com.joeableframework.security.config;

import com.joeableframework.core.security.LoginUserIdProvider;
import com.joeableframework.security.authorization.MethodAuthorizationManager;
import com.joeableframework.security.handler.SecurityErrorHandler;
import com.joeableframework.security.handler.SecurityExceptionHandler;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Role;
import org.springframework.security.authorization.method.AuthorizationManagerBeforeMethodInterceptor;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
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

    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    SecurityErrorHandler joeableSecurityErrorHandler(JsonMapper mapper) {
        return new SecurityErrorHandler(mapper);
    }

    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    SecurityExceptionHandler joeableSecurityExceptionHandler(SecurityErrorHandler errors) {
        return new SecurityExceptionHandler(errors);
    }
}
