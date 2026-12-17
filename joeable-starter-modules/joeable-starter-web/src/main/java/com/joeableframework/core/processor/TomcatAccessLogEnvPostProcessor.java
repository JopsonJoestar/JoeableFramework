package com.joeableframework.core.processor;

import com.joeableframework.core.constant.AccessLogConstant;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.DefaultPropertiesPropertySource;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.ConfigurableEnvironment;

import java.util.HashMap;
import java.util.Map;

@Order(Ordered.LOWEST_PRECEDENCE)
public class TomcatAccessLogEnvPostProcessor implements EnvironmentPostProcessor {

    private static final Map<String, Object> ACCESS_LOG_DEFAULTS = Map.of(
            "server.tomcat.accesslog.enabled", true,
            "server.tomcat.accesslog.directory", "${user.dir}/logs",
            "server.tomcat.accesslog.prefix", "${spring.application.name:joeable}-access",
            "server.tomcat.accesslog.max-days", 14,
            "server.tomcat.accesslog.pattern", AccessLogConstant.DEFAULT_PATTERN);

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Map<String, Object> defaults = new HashMap<>(ACCESS_LOG_DEFAULTS);
        defaults.keySet().removeIf(environment::containsProperty);
        DefaultPropertiesPropertySource.addOrMerge(defaults, environment.getPropertySources());
    }
}
