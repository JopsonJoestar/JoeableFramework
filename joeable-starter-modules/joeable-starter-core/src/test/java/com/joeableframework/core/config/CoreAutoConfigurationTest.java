package com.joeableframework.core.config;

import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CoreAutoConfigurationTest {

    @Test
    void startsWithValidationAndJacksonWithoutWebDependencies() {
        var application = new SpringApplication(TestApplication.class);
        application.setLogStartupInfo(false);
        application.setDefaultProperties(Map.of("logging.file.path", "", "spring.main.banner-mode", "off"));

        assertThat(application.getWebApplicationType()).isEqualTo(WebApplicationType.NONE);
        try (var context = application.run()) {
            assertThat(context.getBean(JsonMapper.class)).isNotNull();
            assertThat(context.getBean(Validator.class)).isNotNull();
            assertThat(context.containsBean("joeableWebMvcAutoConfiguration")).isFalse();
            assertThat(context.containsBean("globalExceptionHandler")).isFalse();
            assertThat(context.containsBean("fileStorageService")).isFalse();
            assertThat(context.containsBean("joeableSysLogAutoConfiguration")).isFalse();
            assertThat(context.containsBean("joeableSysLogExecutor")).isFalse();
            assertThat(context.containsBean("sysLogRecorder")).isFalse();
            assertThat(context.containsBean("joeableForestJsonConverter")).isFalse();
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    static class TestApplication {
    }
}
