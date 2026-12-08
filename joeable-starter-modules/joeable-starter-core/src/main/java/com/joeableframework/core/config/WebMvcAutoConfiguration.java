package com.joeableframework.core.config;

import cn.hutool.core.date.DatePattern;
import com.joeableframework.core.constant.XFileConstant;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.core.env.Environment;
import org.springframework.format.FormatterRegistry;
import org.springframework.format.datetime.standard.DateTimeFormatterFactory;
import org.springframework.format.datetime.standard.Jsr310DateTimeFormatAnnotationFormatterFactory;
import org.springframework.format.datetime.standard.TemporalAccessorParser;
import org.springframework.format.datetime.standard.TemporalAccessorPrinter;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;

@AutoConfiguration("joeableWebMvcAutoConfiguration")
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(WebMvcConfigurer.class)
public class WebMvcAutoConfiguration implements WebMvcConfigurer {

    private final Environment environment;

    public WebMvcAutoConfiguration(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // Spring's implicit origins and headers can be overridden by controller-level CORS rules.
        registry.addMapping("/**")
                .allowedMethods("*")
                .allowCredentials(false);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = XFileConstant.PUBLIC_FILE_DIRECTORY.toAbsolutePath().normalize().toUri().toASCIIString();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(location.endsWith("/") ? location : location + "/");
    }

    @Override
    public void addFormatters(FormatterRegistry registry) {
        addDefaultFormatter(registry, "spring.mvc.format.date", LocalDate.class, DatePattern.NORM_DATE_PATTERN);
        addDefaultFormatter(registry, "spring.mvc.format.time", LocalTime.class, DatePattern.NORM_TIME_PATTERN);
        addDefaultFormatter(registry, "spring.mvc.format.date-time", LocalDateTime.class, DatePattern.NORM_DATETIME_PATTERN);
        // Spring checks the last registered formatter first, so annotated parameters keep priority.
        registry.addFormatterForFieldAnnotation(new Jsr310DateTimeFormatAnnotationFormatterFactory());
    }

    private void addDefaultFormatter(FormatterRegistry registry, String property,
            Class<? extends TemporalAccessor> fieldType, String pattern) {
        if (!StringUtils.hasText(environment.getProperty(property))) {
            DateTimeFormatter formatter = new DateTimeFormatterFactory(pattern).createDateTimeFormatter();
            registry.addFormatterForFieldType(fieldType, new TemporalAccessorPrinter(formatter),
                    new TemporalAccessorParser(fieldType, formatter));
        }
    }
}
