package com.joeableframework.core.config;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.DefaultPropertiesPropertySource;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.util.ClassUtils;

import java.util.Map;

@Order(Ordered.LOWEST_PRECEDENCE)
public class ArthasEnvironmentPostProcessor implements EnvironmentPostProcessor {

    private static final String ARTHAS_CONFIGURATION = "com.alibaba.arthas.spring.ArthasConfiguration";
    private static final String ARTHAS_ENABLED = "spring.arthas.enabled";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (ClassUtils.isPresent(ARTHAS_CONFIGURATION, application.getClassLoader())
                && !environment.containsProperty(ARTHAS_ENABLED)) {
            DefaultPropertiesPropertySource.addOrMerge(
                    Map.of(ARTHAS_ENABLED, false), environment.getPropertySources());
        }
    }
}
