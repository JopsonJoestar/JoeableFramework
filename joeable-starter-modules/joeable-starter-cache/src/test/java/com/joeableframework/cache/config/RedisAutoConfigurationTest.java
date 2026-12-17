package com.joeableframework.cache.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class RedisAutoConfigurationTest {

    private final RedisConnectionFactory connections = mock(RedisConnectionFactory.class);
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(RedisAutoConfiguration.class));

    @Test
    void optionalLibrariesCanBeAbsent() throws Exception {
        for (String missing : List.of("org.springframework.data.redis", "tools.jackson.databind")) {
            try (var loader = new FilteredClassLoader(missing)) {
                runner.withClassLoader(loader).withPropertyValues("spring.cache.type=redis")
                        .run(context -> assertThat(context).hasNotFailed()
                                .doesNotHaveBean("redisTemplate")
                                .doesNotHaveBean("joeableRedisCacheManagerBuilderCustomizer"));
            }
        }
    }

    @Test
    void noBootDataRedisModuleSkipsTemplate() throws Exception {
        try (var loader = new FilteredClassLoader("org.springframework.boot.data.redis")) {
            runner.withClassLoader(loader).run(context -> assertThat(context).hasNotFailed()
                    .doesNotHaveBean("redisTemplate"));
        }
    }

    @Test
    void stringKeysAndJsonValuesDoNotRequireRedisCacheType() {
        runner.withBean(RedisConnectionFactory.class, () -> connections)
                .withPropertyValues("spring.cache.type=simple").run(context -> {
                    assertThat(context).doesNotHaveBean(RedisCacheManagerBuilderCustomizer.class);
                    var template = context.getBean("redisTemplate", RedisTemplate.class);
                    assertThat(template.getConnectionFactory()).isSameAs(connections);
                    assertThat(template.getKeySerializer()).isInstanceOf(StringRedisSerializer.class);
                    assertThat(template.getHashKeySerializer()).isInstanceOf(StringRedisSerializer.class);
                    assertThat(template.getValueSerializer()).isInstanceOf(JacksonJsonRedisSerializer.class);
                    assertThat(template.getHashValueSerializer()).isSameAs(template.getValueSerializer());
                    Object value = template.getValueSerializer().deserialize(
                            "{\"ids\":[1,2]}".getBytes(StandardCharsets.UTF_8));
                    assertThat(value).isEqualTo(Map.of("ids", List.of(1, 2)));
                    verify(connections, never()).getConnection();
                });
    }

    @Test
    void applicationTemplateAndCacheConfigurationTakePrecedence() {
        var template = new RedisTemplate<String, Object>();
        template.setConnectionFactory(connections);
        runner.withPropertyValues("spring.cache.type=redis")
                .withBean("redisTemplate", RedisTemplate.class, () -> template)
                .withBean(RedisCacheConfiguration.class, RedisCacheConfiguration::defaultCacheConfig)
                .run(context -> {
                    assertThat(context.getBean("redisTemplate")).isSameAs(template);
                    assertThat(context).doesNotHaveBean(RedisCacheManagerBuilderCustomizer.class);
                });
    }

    @Test
    void appliesJsonToDefaultAndNamedCachesWithoutReplacingTtl() {
        runner.withBean(RedisConnectionFactory.class, () -> connections)
                .withPropertyValues("spring.cache.type=redis").run(context -> {
                    var named = RedisCacheConfiguration.defaultCacheConfig().entryTtl(Duration.ofMinutes(3));
                    var builder = RedisCacheManager.builder(connections).withCacheConfiguration("names", named);
                    context.getBean(RedisCacheManagerBuilderCustomizer.class).customize(builder);
                    var configured = builder.getCacheConfigurationFor("names").orElseThrow();
                    assertThat(configured.getTtlFunction().getTimeToLive("id", null)).isEqualTo(Duration.ofMinutes(3));
                    for (var config : List.of(builder.cacheDefaults(), configured)) {
                        var pair = config.getValueSerializationPair();
                        var data = Map.of("names", List.of("甲", "乙"));
                        var serialized = pair.write(data);
                        assertThat(StandardCharsets.UTF_8.decode(serialized.duplicate()).toString())
                                .isEqualTo("{\"names\":[\"甲\",\"乙\"]}");
                        assertThat(pair.read(serialized)).isEqualTo(data);
                        assertThat(pair.read(pair.write(null))).isNull();
                    }
                    verify(connections, never()).getConnection();
                });
    }
}
