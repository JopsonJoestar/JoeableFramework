package com.joeableframework.core.config;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.bootstrap.ConfigurableBootstrapContext;
import org.springframework.boot.env.DefaultPropertiesPropertySource;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.ConfigurableEnvironment;

import java.util.HashMap;
import java.util.Map;

@Order(Ordered.LOWEST_PRECEDENCE)
public class LoggingPostProcessor implements EnvironmentPostProcessor {

    private static final Map<String, Object> LOGGING_DEFAULTS = Map.of(
            "logging.level.root", "INFO",
            "logging.file.path", "./logs/${spring.application.name:joeable}",
            "logging.logback.rollingpolicy.max-file-size", "10MB",
            "logging.logback.rollingpolicy.max-history", "30",
            "logging.logback.rollingpolicy.total-size-cap", "1GB");

    public LoggingPostProcessor(ConfigurableBootstrapContext bootstrapContext) {
        bootstrapContext.addCloseListener(event -> event.getApplicationContext().getBeanFactory()
                .registerSingleton("joeableLoggingPostProcessor", this));
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Map<String, Object> defaults = new HashMap<>(LOGGING_DEFAULTS);
        defaults.keySet().removeIf(environment::containsProperty);
        DefaultPropertiesPropertySource.addOrMerge(defaults, environment.getPropertySources());
    }
}
