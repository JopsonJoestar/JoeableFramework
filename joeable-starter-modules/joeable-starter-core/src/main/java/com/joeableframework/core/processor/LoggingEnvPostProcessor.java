package com.joeableframework.core.processor;

import com.joeableframework.core.constant.AccessLogConstant;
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
public class LoggingEnvPostProcessor implements EnvironmentPostProcessor {

    private static final String LOGGING_FILE_NAME = "logging.file.name";

    private static final Map<String, Object> LOGGING_DEFAULTS = Map.of(
            "logging.logback.rollingpolicy.max-file-size", "50MB",
            "logging.logback.rollingpolicy.max-history", "14",
            "server.tomcat.accesslog.enabled", true,
            "server.tomcat.accesslog.directory", "${user.dir}/logs",
            "server.tomcat.accesslog.prefix", "${spring.application.name:joeable}-access",
            "server.tomcat.accesslog.max-days", 14,
            "server.tomcat.accesslog.pattern", AccessLogConstant.DEFAULT_PATTERN);

    public LoggingEnvPostProcessor(ConfigurableBootstrapContext bootstrapContext) {
        bootstrapContext.addCloseListener(event -> event.getApplicationContext().getBeanFactory()
                .registerSingleton("joeableLoggingPostProcessor", this));
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Map<String, Object> defaults = new HashMap<>(LOGGING_DEFAULTS);
        defaults.keySet().removeIf(environment::containsProperty);
        if (!environment.containsProperty(LOGGING_FILE_NAME) && !environment.containsProperty("logging.file.path")) {
            defaults.put(LOGGING_FILE_NAME, "./logs/${spring.application.name:joeable}.log");
        }
        DefaultPropertiesPropertySource.addOrMerge(defaults, environment.getPropertySources());
    }
}
