package com.joeableframework.admin.common.config;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.common.constant.AdminLoginProperties;
import com.joeableframework.admin.modules.logging.service.ISysLoginLogService;
import com.joeableframework.core.config.SysLogAutoConfiguration;
import com.joeableframework.core.config.XFileStorageAutoConfiguration;
import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

@AutoConfiguration(after = MybatisPlusAutoConfiguration.class,
        before = {XFileStorageAutoConfiguration.class, SysLogAutoConfiguration.class})
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(AdminLoginProperties.class)
@ComponentScan(AdminConstant.MODULES_PACKAGE)
@MapperScan(basePackages = AdminConstant.MODULES_PACKAGE, annotationClass = Mapper.class)
public class AdminAutoConfiguration {

    // 匿名登录流量与操作日志隔离，关闭时先排空队列再销毁持久化服务。
    @Bean(defaultCandidate = false)
    ThreadPoolTaskExecutor sysLoginLogExecutor(ISysLoginLogService service) {
        var executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(1024);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        executor.setThreadNamePrefix("joeable-login-log-");
        executor.setDaemon(true);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(5);
        return executor;
    }
}
