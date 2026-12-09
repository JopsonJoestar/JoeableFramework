package com.joeableframework.core.config;

import com.joeableframework.core.logging.ISysLogRecordService;
import com.joeableframework.core.logging.SysLogAspect;
import com.joeableframework.core.logging.SysLogRecorder;
import com.joeableframework.core.security.LoginUserIdProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

@AutoConfiguration("joeableSysLogAutoConfiguration")
@ConditionalOnBean(ISysLogRecordService.class)
public class SysLogAutoConfiguration {

    @Bean(defaultCandidate = false)
    // The service dependency keeps persistence resources alive while the executor drains.
    ThreadPoolTaskExecutor joeableSysLogExecutor(ISysLogRecordService recordService) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(1024);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        executor.setThreadNamePrefix("joeable-sys-log-");
        executor.setDaemon(true);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(5);
        return executor;
    }

    @Bean
    SysLogRecorder sysLogRecorder(@Qualifier("joeableSysLogExecutor") ThreadPoolTaskExecutor executor,
            ISysLogRecordService recordService) {
        return new SysLogRecorder(executor, recordService);
    }

    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    SysLogAspect sysLogAspect(SysLogRecorder recorder, ObjectProvider<LoginUserIdProvider> loginUserIdProvider) {
        return new SysLogAspect(recorder, loginUserIdProvider.getIfAvailable());
    }
}
