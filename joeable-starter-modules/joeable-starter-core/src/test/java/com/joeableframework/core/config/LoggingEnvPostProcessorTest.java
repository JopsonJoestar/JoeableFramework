package com.joeableframework.core.config;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Appender;
import ch.qos.logback.core.rolling.RollingFileAppender;
import ch.qos.logback.core.rolling.TimeBasedRollingPolicy;
import com.joeableframework.core.processor.LoggingEnvPostProcessor;
import org.dromara.x.file.storage.spring.FileStorageAutoConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.bootstrap.DefaultBootstrapContext;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoggingEnvPostProcessorTest {

    @AfterEach
    void closeTheFileAppenderBeforeTemporaryDirectoryCleanup() {
        Logger root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
        Appender<ILoggingEvent> fileAppender = root.getAppender("FILE");
        if (fileAppender != null) {
            root.detachAppender(fileAppender);
            fileAppender.stop();
        }
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"./application-logs", ""})
    void suppliesFileDefaultsWithoutOverridingTheApplicationPath(String filePath) {
        var environment = new StandardEnvironment();
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        if (filePath != null) {
            environment.getPropertySources()
                    .addFirst(new MapPropertySource("application", Map.of("logging.file.path", filePath)));
        }
        new LoggingEnvPostProcessor(new DefaultBootstrapContext())
                .postProcessEnvironment(environment, new SpringApplication());

        assertNull(environment.getProperty("logging.config"));
        assertNull(environment.getProperty("logging.level.root"));
        assertEquals(filePath, environment.getProperty("logging.file.path"));
        assertEquals(filePath == null ? "./logs/joeable.log" : null, environment.getProperty("logging.file.name"));
        assertEquals("50MB", environment.getProperty("logging.logback.rollingpolicy.max-file-size"));
        assertEquals("14", environment.getProperty("logging.logback.rollingpolicy.max-history"));
        assertNull(environment.getProperty("logging.logback.rollingpolicy.total-size-cap"));
    }

    @Test
    void honorsFileOverridesAndStartsWithoutDataSource(@TempDir Path directory) throws Exception {
        Path file = directory.resolve("logging-override.log");
        try (var context = new SpringApplicationBuilder(TestApplication.class).web(WebApplicationType.NONE)
                .properties("spring.main.banner-mode=off", "logging.file.name=" + file, "logging.level.root=DEBUG",
                        "logging.threshold.console=WARN", "logging.logback.rollingpolicy.max-history=2")
                .run()) {
            assertNull(context.getEnvironment().getProperty("logging.config"));
            assertEquals("DEBUG", context.getEnvironment().getProperty("logging.level.root"));
            assertEquals("2", context.getEnvironment().getProperty("logging.logback.rollingpolicy.max-history"));
            Logger root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
            var appender = assertInstanceOf(RollingFileAppender.class, root.getAppender("FILE"));
            var policy = assertInstanceOf(TimeBasedRollingPolicy.class, appender.getRollingPolicy());
            assertEquals(2, policy.getMaxHistory());
            assertInstanceOf(LoggingEnvPostProcessor.class, context.getBean("joeableLoggingPostProcessor"));
            assertTrue(context.getBeansOfType(DataSource.class).isEmpty());
            assertTrue(LoggerFactory.getLogger(FileStorageAutoConfiguration.class).isWarnEnabled());
            LoggerFactory.getLogger(LoggingEnvPostProcessorTest.class).debug("Core file logging test marker");
        }

        String log = Files.readString(file);
        assertTrue(log.contains("Core file logging test marker"));
        assertFalse(log.contains("没有找到 FileRecorder 的实现类"));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void honorsTheApplicationXmlRootLevel(boolean overrideRootLevel, @TempDir Path directory) throws IOException {
        Path config = directory.resolve("application-logback.xml");
        Files.writeString(config, """
                <configuration>
                    <property name="FILE_LOG_PATTERN" value="application-xml %msg%n"/>
                    <include resource="com/joeableframework/core/logging/logback-common.xml"/>
                    <root level="WARN">
                        <appender-ref ref="CONSOLE"/>
                        <appender-ref ref="FILE"/>
                    </root>
                </configuration>
                """);
        Path file = directory.resolve("application.log");
        String configLocation = config.toUri().toString();
        var application = new SpringApplicationBuilder(TestApplication.class).web(WebApplicationType.NONE)
                .properties("spring.main.banner-mode=off", "logging.config=" + configLocation, "logging.file.name=" + file);
        if (overrideRootLevel) {
            application.properties("logging.level.root=INFO");
        }

        try (var context = application.run()) {
            assertEquals(configLocation, context.getEnvironment().getProperty("logging.config"));
            var logger = LoggerFactory.getLogger(LoggingEnvPostProcessorTest.class);
            logger.info("Core application info marker");
            logger.warn("Core application warn marker");
        }

        var log = Files.readAllLines(file);
        assertEquals(overrideRootLevel ? 1L : 0L,
                log.stream().filter("application-xml Core application info marker"::equals).count());
        assertEquals(1L, log.stream().filter("application-xml Core application warn marker"::equals).count());
    }

    @Test
    void writesTheCommonFormatAndStackTrace(@TempDir Path directory) throws IOException {
        Path config = directory.resolve("application-logback.xml");
        Files.writeString(config, """
                <configuration>
                    <include resource="com/joeableframework/core/logging/logback-common.xml"/>
                    <root level="INFO">
                        <appender-ref ref="FILE"/>
                    </root>
                </configuration>
                """);
        Path file = directory.resolve("common-format.log");
        try (var context = new SpringApplicationBuilder(TestApplication.class).web(WebApplicationType.NONE)
                .properties("spring.main.banner-mode=off", "spring.application.name=joeable-test",
                        "logging.config=" + config.toUri(), "logging.file.name=" + file)
                .run()) {
            assertEquals("joeable-test", context.getEnvironment().getProperty("spring.application.name"));
            LoggerFactory.getLogger("joeable.logging.test")
                    .error("Core common format marker", new IllegalStateException("Core common stack marker"));
        }

        String log = Files.readString(file);
        String entry = "ERROR [joeable-test] [" + Thread.currentThread().getName()
                + "] joeable.logging.test - Core common format marker";
        assertEquals(1L, log.lines().filter(line -> line.endsWith(entry)).count());
        assertTrue(log.contains("java.lang.IllegalStateException: Core common stack marker"));
        assertTrue(log.contains("at " + getClass().getName() + ".writesTheCommonFormatAndStackTrace("));
    }

    @EnableAutoConfiguration
    @Configuration(proxyBeanMethods = false)
    static class TestApplication {
    }
}
