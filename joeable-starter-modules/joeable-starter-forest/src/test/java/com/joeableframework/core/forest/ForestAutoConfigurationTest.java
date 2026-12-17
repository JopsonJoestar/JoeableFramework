package com.joeableframework.core.forest;

import com.dtflys.forest.config.ForestConfiguration;
import com.dtflys.forest.converter.json.ForestJsonConverter;
import com.joeableframework.core.forest.converter.ForestJackson3Converter;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.StreamWriteFeature;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ForestAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner().withUserConfiguration(TestApplication.class);

    @Test
    void forestUsesTheApplicationMapper() {
        var mapper = JsonMapper.builder().enable(StreamWriteFeature.WRITE_BIGDECIMAL_AS_PLAIN).build();
        contextRunner.withBean(JsonMapper.class, () -> mapper).run(context -> {
            assertThat(context).hasSingleBean(ForestJsonConverter.class);
            var converter = context.getBean(ForestJsonConverter.class);
            assertThat(converter).isInstanceOf(ForestJackson3Converter.class);
            assertThat(context.getBean(ForestConfiguration.class).getJsonConverter()).isSameAs(converter);
            assertThat(converter.encodeToString(new BigDecimal("1E+4"))).isEqualTo("10000");
        });
    }

    @Test
    void backsOffForApplicationConverter() {
        var converter = new ForestJackson3Converter(JsonMapper.builder().build());
        contextRunner.withBean(ForestJsonConverter.class, () -> converter).run(context -> {
            assertThat(context).doesNotHaveBean("joeableForestJsonConverter");
            assertThat(context.getBean(ForestConfiguration.class).getJsonConverter()).isSameAs(converter);
        });
    }

    @Test
    void backsOffForConfiguredConverterType() {
        contextRunner.withPropertyValues("forest.converters.json.type=" + ForestJackson3Converter.class.getName())
                .run(context -> {
                    assertThat(context).hasNotFailed().doesNotHaveBean("joeableForestJsonConverter");
                    assertThat(context.getBean(ForestConfiguration.class).getJsonConverter())
                            .isInstanceOf(ForestJackson3Converter.class);
                });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    static class TestApplication {
    }
}
