package com.joeableframework.core.config;

import com.joeableframework.core.handler.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.handler.SimpleUrlHandlerMapping;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

class WebAutoConfigurationTest {

    private final WebApplicationContextRunner runner =
            new WebApplicationContextRunner().withUserConfiguration(TestApplication.class);

    @Test
    void enablesMvcAndJacksonWithoutFileStorageOrForest() {
        runner.run(context -> {
            assertThat(context).hasSingleBean(JsonMapper.class)
                    .hasSingleBean(WebMvcAutoConfiguration.class)
                    .hasSingleBean(GlobalExceptionHandler.class)
                    .doesNotHaveBean("joeableForestJsonConverter")
                    .doesNotHaveBean("fileStorageService")
                    .doesNotHaveBean("sysLogAspect")
                    .doesNotHaveBean("sysLogRecorder")
                    .doesNotHaveBean("joeableSysLogExecutor");
            var resources = context.getBean("resourceHandlerMapping", SimpleUrlHandlerMapping.class);
            assertThat(resources.getHandlerMap()).doesNotContainKey("/uploads/**");
        });
    }

    @Test
    void backsOffForApplicationExceptionHandler() {
        var handler = new GlobalExceptionHandler();
        runner.withBean(GlobalExceptionHandler.class, () -> handler).run(context -> {
            assertThat(context).hasSingleBean(GlobalExceptionHandler.class);
            assertThat(context.getBean(GlobalExceptionHandler.class)).isSameAs(handler);
        });
    }

    @ParameterizedTest
    @CsvSource({",2026-04-17", "dd/MM/yyyy,17/04/2026"})
    void bindsDatesAndTimesWithApplicationAndParameterOverrides(String format, String date) {
        var application = format == null ? runner : runner.withPropertyValues("spring.mvc.format.date=" + format);
        application.withUserConfiguration(DateController.class).run(context -> {
            var mvc = MockMvcBuilders.webAppContextSetup(context).build();
            var response = mvc.perform(patch("/dates")
                    .param("date", date)
                    .param("time", "14:15:16")
                    .param("timestamp", "2026-04-17 14:15:16")
                    .param("custom", "18.04.2026")).andReturn().getResponse();
            assertThat(response.getContentAsString())
                    .isEqualTo("2026-04-17|14:15:16|2026-04-17T14:15:16|2026-04-18");
        });
    }

    @Test
    void acceptsCorsPreflightWithoutCredentials() {
        runner.withUserConfiguration(DateController.class).run(context -> {
            var mvc = MockMvcBuilders.webAppContextSetup(context).build();
            var response = mvc.perform(options("/dates")
                    .header(HttpHeaders.ORIGIN, "https://client.example")
                    .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PATCH")).andReturn().getResponse();
            assertThat(response.getStatus()).isEqualTo(200);
            assertThat(response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN)).isEqualTo("*");
            assertThat(response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS)).contains("PATCH");
            assertThat(response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS)).isNull();
        });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    static class TestApplication {
    }

    @RestController
    static class DateController {

        @PatchMapping("/dates")
        String dates(@RequestParam("date") LocalDate date, @RequestParam("time") LocalTime time,
                @RequestParam("timestamp") LocalDateTime timestamp,
                @RequestParam("custom") @DateTimeFormat(pattern = "dd.MM.yyyy") LocalDate custom) {
            return date + "|" + time + "|" + timestamp + "|" + custom;
        }
    }
}
