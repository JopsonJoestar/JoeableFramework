package com.joeableframework.cache.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.annotation.EnableCaching;

@AutoConfiguration(value = "joeableCacheAutoConfiguration",
        before = org.springframework.boot.cache.autoconfigure.CacheAutoConfiguration.class)
@ConditionalOnProperty(prefix = "spring.cache", name = "type")
@EnableCaching
public class CacheAutoConfiguration {
}
