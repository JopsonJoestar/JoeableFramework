package com.joeableframework.website.ecwms.config;

import com.joeableframework.admin.modules.system.session.LoginSessionUnavailableException;
import com.joeableframework.security.handler.SecurityErrorHandler;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
public class SecurityConfiguration {

    private static final String SIGN_IN = "/system/login/sign-in";
    private static final String SIGN_OUT = "/system/login/sign-out";

    @Bean
    @Order(1)
    SecurityFilterChain loginFilterChain(HttpSecurity http) {
        // 登录和登出自行处理凭证，已失效的 Bearer 不能阻止重新登录或幂等登出。
        return statelessApi(http)
                .securityMatcher(SIGN_IN, SIGN_OUT)
                .csrf(csrf -> csrf.ignoringRequestMatchers(SIGN_IN, SIGN_OUT))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, SIGN_IN, SIGN_OUT).permitAll()
                        .anyRequest().denyAll())
                .build();
    }

    @Bean
    SecurityFilterChain businessFilterChain(HttpSecurity http,
            @Qualifier("loginSessionAuthenticationManager") AuthenticationManager sessions,
            SecurityErrorHandler errors,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        AuthenticationEntryPoint unauthorized = (request, response, failure) -> {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            errors.commence(request, response, failure);
        };
        var bearer = new BearerTokenAuthenticationFilter(sessions);
        bearer.setAuthenticationEntryPoint(unauthorized);
        bearer.setAuthenticationFailureHandler((request, response, failure) -> {
            if (failure.getCause() instanceof LoginSessionUnavailableException unavailable) {
                // 过滤器运行在 DispatcherServlet 之前，复用 MVC 对存储故障的 503 映射。
                if (exceptionResolver.resolveException(request, response, null, unavailable) == null) {
                    throw unavailable;
                }
                return;
            }
            unauthorized.commence(request, response, failure);
        });
        return statelessApi(http)
                .csrf(csrf -> csrf.ignoringRequestMatchers("/rights/sys-user/**"))
                .addFilter(bearer)
                .exceptionHandling(ex -> ex.authenticationEntryPoint(unauthorized).accessDeniedHandler(errors))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .anyRequest().authenticated())
                .build();
    }

    private static HttpSecurity statelessApi(HttpSecurity http) {
        return http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable);
    }
}
