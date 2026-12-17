package com.joeableframework.website.ecwms.config;

import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysUserDisplay;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.SimpleCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

@Configuration(proxyBeanMethods = false)
public class SysUserDisplayCacheConfiguration implements CachingConfigurer {

    private static final Logger log = LoggerFactory.getLogger(SysUserDisplayCacheConfiguration.class);

    @Bean
    RedisCacheManagerBuilderCustomizer sysUserDisplayCache() {
        return builder -> {
            String name = AdminConstant.SYS_USER_DISPLAY_CACHE;
            var defaults = builder.getCacheConfigurationFor(name).orElseGet(builder::cacheDefaults);
            builder.withCacheConfiguration(name, defaults.serializeValuesWith(
                    SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(SysUserDisplay.class))));
        };
    }

    @Override
    public CacheErrorHandler errorHandler() {
        return new SimpleCacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
                if (AdminConstant.SYS_USER_DISPLAY_CACHE.equals(cache.getName())) {
                    log.warn("用户展示缓存读取失败，回源数据库", exception);
                    return;
                }
                super.handleCacheGetError(exception, cache, key);
            }

            @Override
            public void handleCachePutError(RuntimeException exception, Cache cache, Object key, @Nullable Object value) {
                if (AdminConstant.SYS_USER_DISPLAY_CACHE.equals(cache.getName())) {
                    log.warn("用户展示缓存写入失败", exception);
                    return;
                }
                super.handleCachePutError(exception, cache, key, value);
            }

            @Override
            public void handleCacheEvictError(RuntimeException exception, Cache cache, Object key) {
                if (AdminConstant.SYS_USER_DISPLAY_CACHE.equals(cache.getName())) {
                    log.warn("用户展示缓存清理失败，等待缓存到期", exception);
                    return;
                }
                super.handleCacheEvictError(exception, cache, key);
            }
        };
    }
}
