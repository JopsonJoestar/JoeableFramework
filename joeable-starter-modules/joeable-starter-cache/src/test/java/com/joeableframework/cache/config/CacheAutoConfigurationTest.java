package com.joeableframework.cache.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.cache.support.NoOpCacheManager;

import static org.assertj.core.api.Assertions.assertThat;

class CacheAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(CacheAutoConfiguration.class,
                    org.springframework.boot.cache.autoconfigure.CacheAutoConfiguration.class))
            .withBean(Counter.class);

    @Test
    void missingTypeLeavesCachingDisabled() {
        runner.run(context -> {
            assertThat(context).doesNotHaveBean(CacheManager.class);
            Counter counter = context.getBean(Counter.class);
            assertThat(counter.next()).isOne();
            assertThat(counter.next()).isEqualTo(2);
        });
    }

    @Test
    void simpleCacheWorksWithoutRedisAndWithoutServlets() throws Exception {
        try (var loader = new FilteredClassLoader("org.springframework.data.redis", "jakarta.servlet")) {
            runner.withClassLoader(loader).withPropertyValues("spring.cache.type=simple").run(context -> {
                assertThat(context).hasSingleBean(ConcurrentMapCacheManager.class);
                Counter counter = context.getBean(Counter.class);
                assertThat(counter.next()).isOne();
                assertThat(counter.next()).isOne();
            });
        }
    }

    @Test
    void noneBypassesStorage() {
        runner.withPropertyValues("spring.cache.type=none").run(context -> {
            assertThat(context).hasSingleBean(NoOpCacheManager.class);
            Counter counter = context.getBean(Counter.class);
            assertThat(counter.next()).isOne();
            assertThat(counter.next()).isEqualTo(2);
        });
    }

    @Test
    void keepsApplicationCacheManager() {
        var manager = new ConcurrentMapCacheManager();
        runner.withPropertyValues("spring.cache.type=simple").withBean(CacheManager.class, () -> manager)
                .run(context -> {
                    assertThat(context).hasSingleBean(CacheManager.class);
                    assertThat(context.getBean(CacheManager.class)).isSameAs(manager);
                });
    }

    public static class Counter {
        private int calls;

        @Cacheable("counter")
        public int next() {
            return ++calls;
        }
    }
}
