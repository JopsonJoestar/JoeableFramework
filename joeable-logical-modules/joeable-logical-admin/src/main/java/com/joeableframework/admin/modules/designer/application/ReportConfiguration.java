package com.joeableframework.admin.modules.designer.application;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import java.util.concurrent.ThreadPoolExecutor;

@Configuration(proxyBeanMethods = false)
public class ReportConfiguration {
    @Bean
    ThreadPoolTaskExecutor reportQueryExecutor() {
        var executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix("report-query-");
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(16);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        return executor;
    }
}
