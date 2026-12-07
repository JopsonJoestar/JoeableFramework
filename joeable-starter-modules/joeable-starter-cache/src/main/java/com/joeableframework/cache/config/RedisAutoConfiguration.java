package com.joeableframework.cache.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import org.springframework.data.redis.serializer.RedisSerializer;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@AutoConfiguration(value = "joeableRedisAutoConfiguration",
        before = org.springframework.boot.cache.autoconfigure.CacheAutoConfiguration.class,
        beforeName = {
                RedisAutoConfiguration.DATA_REDIS_AUTO_CONFIGURATION,
                RedisAutoConfiguration.REDISSON_AUTO_CONFIGURATION
        })
@ConditionalOnClass({RedisTemplate.class, JsonMapper.class})
public class RedisAutoConfiguration {

    static final String DATA_REDIS_AUTO_CONFIGURATION =
            "org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration";
    static final String REDISSON_AUTO_CONFIGURATION =
            "org.redisson.spring.starter.RedissonAutoConfigurationV4";
    private static final String REDIS_TEMPLATE = "redisTemplate";

    @Bean(REDIS_TEMPLATE)
    @ConditionalOnClass(name = DATA_REDIS_AUTO_CONFIGURATION)
    @ConditionalOnMissingBean(name = REDIS_TEMPLATE)
    RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory,
            ObjectProvider<JsonMapper> jsonMappers) {
        JsonMapper mapper = jsonMappers.getIfUnique(JsonMapper::new);
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(RedisSerializer.string());
        template.setHashKeySerializer(RedisSerializer.string());
        template.setDefaultSerializer(new JacksonJsonRedisSerializer<>(mapper, Object.class));
        return template;
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    @ConditionalOnProperty(prefix = "spring.cache", name = "type", havingValue = "redis")
    @ConditionalOnMissingBean(RedisCacheConfiguration.class)
    RedisCacheManagerBuilderCustomizer joeableRedisCacheManagerBuilderCustomizer() {
        JsonMapper mapper = JsonMapper.builder().build();
        SerializationPair<Object> values = SerializationPair.fromSerializer(
                new JacksonJsonRedisSerializer<>(mapper, mapper.constructType(Object.class)));

        return builder -> {
            builder.cacheDefaults(builder.cacheDefaults().serializeValuesWith(values));
            // Boot registers initial caches with the defaults available before customization.
            for (String cacheName : List.copyOf(builder.getConfiguredCaches())) {
                RedisCacheConfiguration configuration = builder.getCacheConfigurationFor(cacheName).orElseThrow();
                builder.withCacheConfiguration(cacheName, configuration.serializeValuesWith(values));
            }
        };
    }
}
