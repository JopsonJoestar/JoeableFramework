package com.joeableframework.website.ecwms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Duration;

@Configuration(proxyBeanMethods = false)
public class StaticResourceSecurityConfiguration implements WebMvcConfigurer {

    private static final String[] STATIC_PATHS = {
            "/", "/index.html", "/favicon.ico", "/_app-config-*.js", "/assets/**"
    };

    @Bean
    @Order(2)
    SecurityFilterChain staticResourceFilterChain(HttpSecurity http) {
        return http.securityMatchers(matchers -> matchers
                        .requestMatchers(HttpMethod.GET, STATIC_PATHS)
                        .requestMatchers(HttpMethod.HEAD, STATIC_PATHS))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 仅构建时带内容哈希的资源长期缓存，首页和运行配置沿用 Security 的 no-store。
        registry.addResourceHandler("/assets/**")
                .addResourceLocations("classpath:/static/assets/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());
    }
}
