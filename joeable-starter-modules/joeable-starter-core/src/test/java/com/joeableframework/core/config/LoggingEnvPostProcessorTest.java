package com.joeableframework.core.config;

import com.joeableframework.core.processor.LoggingEnvPostProcessor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.bootstrap.DefaultBootstrapContext;
import org.springframework.boot.env.DefaultPropertiesPropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LoggingEnvPostProcessorTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"./application-logs", ""})
    void suppliesFileDefaultsWithoutOverridingTheApplicationPath(String filePath) {
        var environment = environmentWithDefaults(filePath == null ? Map.of() : Map.of("logging.file.path", filePath));

        assertNull(environment.getProperty("logging.config"));
        assertNull(environment.getProperty("logging.level.root"));
        assertEquals(filePath, environment.getProperty("logging.file.path"));
        assertEquals(filePath == null ? "./logs/joeable.log" : null, environment.getProperty("logging.file.name"));
        assertEquals("50MB", environment.getProperty("logging.logback.rollingpolicy.max-file-size"));
        assertEquals("14", environment.getProperty("logging.logback.rollingpolicy.max-history"));
        assertNull(environment.getProperty("logging.logback.rollingpolicy.total-size-cap"));
    }

    @Test
    void preservesApplicationLoggingOverrides() {
        var environment = environmentWithDefaults(Map.of(
                "logging.file.name", "./custom.log",
                "logging.logback.rollingpolicy.max-history", "2"));

        assertEquals("./custom.log", environment.getProperty("logging.file.name"));
        assertEquals("2", environment.getProperty("logging.logback.rollingpolicy.max-history"));
        assertNull(environment.getProperty("server.tomcat.accesslog.enabled"));
        assertNull(environment.getProperty("server.tomcat.accesslog.pattern"));
    }

    private static StandardEnvironment environmentWithDefaults(Map<String, Object> applicationDefaults) {
        var environment = new StandardEnvironment();
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        DefaultPropertiesPropertySource.addOrMerge(applicationDefaults, environment.getPropertySources());
        new LoggingEnvPostProcessor(new DefaultBootstrapContext())
                .postProcessEnvironment(environment, new SpringApplication());
        return environment;
    }
}
