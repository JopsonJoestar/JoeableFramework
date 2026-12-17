package com.joeableframework.core.config;

import com.joeableframework.core.constant.AccessLogConstant;
import com.joeableframework.core.processor.TomcatAccessLogEnvPostProcessor;
import org.apache.catalina.connector.Connector;
import org.apache.catalina.connector.Request;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.DefaultPropertiesPropertySource;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.core.Ordered;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.context.support.StandardServletEnvironment;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

class TomcatAccessLogEnvPostProcessorTest {

    @Test
    void suppliesTomcatAccessLogDefaults() {
        var environment = environmentWithDefaults(Map.of("user.dir", "/work"));

        assertEquals(Boolean.TRUE, environment.getProperty("server.tomcat.accesslog.enabled", Boolean.class));
        assertEquals("/work/logs", environment.getProperty("server.tomcat.accesslog.directory"));
        assertEquals("joeable-access", environment.getProperty("server.tomcat.accesslog.prefix"));
        assertEquals("14", environment.getProperty("server.tomcat.accesslog.max-days"));
        assertEquals("%t %a %m %{joeable.accessLogPath}r %s %{ms}Tms %B",
                environment.getProperty("server.tomcat.accesslog.pattern"));
    }

    @Test
    void stripsPathParametersBeforeTheDefaultAccessLogReadsTheRequest() throws Exception {
        try (var context = servletContext(Map.of())) {
            var registration = context.getBean("joeableAccessLogPathFilter", FilterRegistrationBean.class);
            var coyote = new org.apache.coyote.Request();
            String rawPath = "/orders;view=recent/42;session=sample";
            coyote.requestURI().setString(rawPath);
            coyote.queryString().setString("status=open");
            var request = new Request(new Connector(), coyote);

            assertEquals(Ordered.HIGHEST_PRECEDENCE, registration.getOrder());
            registration.getFilter().doFilter(request, null, (filtered, response) -> {
                assertSame(request, filtered);
                assertEquals("/orders/42", filtered.getAttribute(AccessLogConstant.PATH_ATTRIBUTE));
            });
            assertEquals(rawPath, request.getRequestURI());
        }
    }

    @Test
    void omitsThePathFilterWhenTheApplicationUsesACustomLogFormat() {
        try (var context = servletContext(Map.of("server.tomcat.accesslog.pattern", "%m %U %s"))) {
            assertFalse(context.containsBean("joeableAccessLogPathFilter"));
        }
    }

    @Test
    void preservesApplicationAccessLogOverrides() {
        var environment = environmentWithDefaults(Map.of(
                "server.tomcat.accesslog.enabled", false,
                "server.tomcat.accesslog.directory", "/access",
                "server.tomcat.accesslog.prefix", "custom-access",
                "server.tomcat.accesslog.max-days", "3",
                "server.tomcat.accesslog.pattern", "%m %U %s"));

        assertEquals(Boolean.FALSE, environment.getProperty("server.tomcat.accesslog.enabled", Boolean.class));
        assertEquals("/access", environment.getProperty("server.tomcat.accesslog.directory"));
        assertEquals("custom-access", environment.getProperty("server.tomcat.accesslog.prefix"));
        assertEquals("3", environment.getProperty("server.tomcat.accesslog.max-days"));
        assertEquals("%m %U %s", environment.getProperty("server.tomcat.accesslog.pattern"));
    }

    private static StandardEnvironment environmentWithDefaults(Map<String, Object> applicationDefaults) {
        var environment = new StandardServletEnvironment();
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        DefaultPropertiesPropertySource.addOrMerge(applicationDefaults, environment.getPropertySources());
        new TomcatAccessLogEnvPostProcessor().postProcessEnvironment(environment, new SpringApplication());
        return environment;
    }

    private static AnnotationConfigWebApplicationContext servletContext(Map<String, Object> applicationDefaults) {
        var context = new AnnotationConfigWebApplicationContext();
        context.setEnvironment(environmentWithDefaults(applicationDefaults));
        context.register(WebMvcAutoConfiguration.class);
        context.refresh();
        return context;
    }
}
