package com.joeableframework.core.config;

import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.core.logging.ISysLogRecordService;
import com.joeableframework.core.logging.SysLogAspect;
import com.joeableframework.core.logging.SysLogRecorder;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class LoggingAutoConfigurationTest {

    @Test
    void nonServletApplicationKeepsManualLoggingWithoutMvcOrAspect() {
        new ApplicationContextRunner().withUserConfiguration(TestApplication.class)
                .withBean(ISysLogRecordService.class, () -> record -> {})
                .run(context -> assertThat(context)
                        .hasSingleBean(SysLogRecorder.class)
                        .doesNotHaveBean(SysLogAspect.class)
                        .doesNotHaveBean(WebMvcAutoConfiguration.class)
                        .doesNotHaveBean(GlobalExceptionHandler.class));
    }

    @Test
    void servletApplicationWithoutRecordServiceSkipsLogging() {
        new WebApplicationContextRunner().withUserConfiguration(TestApplication.class)
                .run(context -> assertThat(context)
                        .doesNotHaveBean("joeableSysLogExecutor")
                        .doesNotHaveBean(SysLogRecorder.class)
                        .doesNotHaveBean(SysLogAspect.class));
    }

    @Test
    void servletWithoutMvcKeepsManualLogging() throws Exception {
        try (var loader = new FilteredClassLoader("org.springframework.web.servlet")) {
            new WebApplicationContextRunner().withClassLoader(loader)
                    .withConfiguration(AutoConfigurations.of(SysLogAutoConfiguration.class,
                            SysLogWebAutoConfiguration.class))
                    .withBean(ISysLogRecordService.class, () -> record -> {})
                    .run(context -> assertThat(context)
                            .hasBean("joeableSysLogExecutor")
                            .hasSingleBean(SysLogRecorder.class)
                            .doesNotHaveBean("sysLogAspect"));
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    static class TestApplication {
    }
}
