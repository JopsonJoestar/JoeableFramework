package com.joeableframework.core.config;

import com.dtflys.forest.converter.json.ForestJsonConverter;
import com.joeableframework.core.forest.converter.ForestJackson3Converter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.NoneNestedConditions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import tools.jackson.databind.json.JsonMapper;

@AutoConfiguration("joeableForestAutoConfiguration")
@ConditionalOnClass({ForestJsonConverter.class, JsonMapper.class})
public class ForestAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(ForestJsonConverter.class)
    @Conditional(DefaultJsonConverterCondition.class)
    ForestJsonConverter joeableForestJsonConverter(JsonMapper mapper) {
        return new ForestJackson3Converter(mapper);
    }

    static class DefaultJsonConverterCondition extends NoneNestedConditions {

        DefaultJsonConverterCondition() {
            super(ConfigurationPhase.REGISTER_BEAN);
        }

        @ConditionalOnProperty("forest.converters.json.type")
        static class ConfiguredConverter {
        }
    }
}
