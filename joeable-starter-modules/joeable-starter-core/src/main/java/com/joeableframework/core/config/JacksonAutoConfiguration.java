package com.joeableframework.core.config;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.joeableframework.core.jackson.serializer.BigDecimalNumberSerializer;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.core.annotation.Order;
import tools.jackson.core.StreamWriteFeature;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Locale;
import java.util.TimeZone;

@AutoConfiguration("joeableJacksonAutoConfiguration")
@ConditionalOnClass({JsonMapper.class, JsonMapperBuilderCustomizer.class})
public class JacksonAutoConfiguration {

    @Order(-1)
    @Bean("joeableJsonMapperBuilderCustomizer")
    JsonMapperBuilderCustomizer jsonMapperBuilderCustomizer() {
        return builder -> builder.defaultLocale(Locale.CHINA)
                .defaultTimeZone(TimeZone.getDefault())
                .changeDefaultPropertyInclusion(inclusion -> inclusion.withValueInclusion(JsonInclude.Include.ALWAYS))
                .enable(StreamWriteFeature.WRITE_BIGDECIMAL_AS_PLAIN)
                .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS,
                        DateTimeFeature.WRITE_DURATIONS_AS_TIMESTAMPS)
                .enable(DateTimeFeature.WRITE_UTC_AS_OFFSET,
                        DateTimeFeature.WRITE_DATES_WITH_CONTEXT_TIME_ZONE,
                        DateTimeFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
                .withConfigOverride(LocalDate.class,
                        config -> config.setFormat(strictDateTimeFormat(DatePattern.NORM_DATE_PATTERN)))
                .withConfigOverride(LocalTime.class,
                        config -> config.setFormat(strictDateTimeFormat(DatePattern.NORM_TIME_PATTERN)))
                .withConfigOverride(LocalDateTime.class,
                        config -> config.setFormat(strictDateTimeFormat(DatePattern.NORM_DATETIME_PATTERN)))
                .addModule(new SimpleModule("joeable-bigdecimal-module")
                        .addSerializer(BigDecimal.class, new BigDecimalNumberSerializer()));
    }

    private static JsonFormat.Value strictDateTimeFormat(String pattern) {
        return JsonFormat.Value.forPattern(pattern.replace("yyyy", "uuuu")).withLenient(false);
    }
}
