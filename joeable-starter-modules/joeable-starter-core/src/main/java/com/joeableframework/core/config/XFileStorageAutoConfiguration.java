package com.joeableframework.core.config;

import org.dromara.x.file.storage.core.FileStorageService;
import org.dromara.x.file.storage.core.recorder.DefaultFileRecorder;
import org.dromara.x.file.storage.core.recorder.FileRecorder;
import org.dromara.x.file.storage.spring.EnableFileStorage;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@AutoConfiguration
@ConditionalOnMissingBean(FileStorageService.class)
@EnableFileStorage
public class XFileStorageAutoConfiguration {

    // Spring processes nested configurations before imports, so the SDK sees the default recorder first.
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnMissingBean({FileRecorder.class, FileStorageService.class})
    static class DefaultFileRecorderConfiguration {

        @Bean
        DefaultFileRecorder fileRecorder() {
            return new DefaultFileRecorder();
        }
    }
}
