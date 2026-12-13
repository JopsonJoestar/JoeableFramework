package com.joeableframework.admin.common.config;

import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.service.ISysRightsExtraService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.system.security.BearerTokenAuthenticationProvider;
import com.joeableframework.admin.modules.system.security.LoginUserDetailsService;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore;
import com.joeableframework.core.exception.ServiceUnavailableException;
import com.joeableframework.security.config.SecurityAutoConfiguration;
import com.joeableframework.security.handler.SecurityErrorHandler;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.ManagementWebSecurityAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.servlet.HandlerExceptionResolver;

@AutoConfiguration(after = {AdminAutoConfiguration.class, SecurityAutoConfiguration.class},
        before = {ServletWebSecurityAutoConfiguration.class, ManagementWebSecurityAutoConfiguration.class})
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class AdminSecurityAutoConfiguration {

    private static final String SIGN_IN = "/system/login/sign-in";
    private static final String SIGN_OUT = "/system/login/sign-out";

    @Bean
    AuthenticationManager loginAuthenticationManager(
            LoginUserDetailsService loginUserDetailsService,
            PasswordEncoder passwordEncoder,
            LoginCredentialStore loginCredentialStore,
            ISysRightsService sysRightsService,
            ISysRightsExtraService sysRightsExtraService,
            ISysResService sysResService) {
        var passwordProvider = new DaoAuthenticationProvider(loginUserDetailsService);
        passwordProvider.setPasswordEncoder(passwordEncoder);

        var bearerTokenProvider = new BearerTokenAuthenticationProvider(
                loginCredentialStore, sysRightsService, sysRightsExtraService, sysResService);

        return new ProviderManager(passwordProvider, bearerTokenProvider);
    }

    @Bean
    @Order(1)
    SecurityFilterChain loginFilterChain(HttpSecurity http) {
        // 登录和登出自行处理凭证，已失效的 Bearer 不能阻止重新登录或幂等登出。
        return configureStatelessApi(http)
                .securityMatcher(SIGN_IN, SIGN_OUT)
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, SIGN_IN, SIGN_OUT).permitAll()
                        .anyRequest().denyAll())
                .build();
    }

    @Bean
    @Order(Ordered.LOWEST_PRECEDENCE)
    SecurityFilterChain bearerTokenFilterChain(HttpSecurity http,
            @Qualifier("loginAuthenticationManager") AuthenticationManager loginAuthenticationManager,
            SecurityErrorHandler securityErrorHandler,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        AuthenticationEntryPoint unauthorized = (request, response, failure) -> {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            securityErrorHandler.commence(request, response, failure);
        };
        var bearerTokenFilter = new BearerTokenAuthenticationFilter(loginAuthenticationManager);
        bearerTokenFilter.setAuthenticationEntryPoint(unauthorized);
        bearerTokenFilter.setAuthenticationFailureHandler((request, response, failure) -> {
            if (failure.getCause() instanceof ServiceUnavailableException unavailable) {
                // 过滤器运行在 DispatcherServlet 之前，复用 MVC 对存储故障的 503 映射。
                if (exceptionResolver.resolveException(request, response, null, unavailable) == null) {
                    throw unavailable;
                }
                return;
            }
            unauthorized.commence(request, response, failure);
        });
        // 此链只接收 Authorization 请求头中的 Bearer。依赖 Cookie 的接口需用独立链保留 CSRF 保护。
        return configureStatelessApi(http)
                .csrf(AbstractHttpConfigurer::disable)
                .addFilter(bearerTokenFilter)
                .exceptionHandling(ex -> ex.authenticationEntryPoint(unauthorized).accessDeniedHandler(securityErrorHandler))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .anyRequest().authenticated())
                .build();
    }

    private static HttpSecurity configureStatelessApi(HttpSecurity http) {
        return http.sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable);
    }
}
