package com.joeableframework.core.config;

import com.joeableframework.core.logging.ISysLogRecordService;
import com.joeableframework.core.logging.SysLogAspect;
import com.joeableframework.core.logging.SysLogRecorder;
import com.joeableframework.core.security.LoginUserIdProvider;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.HandlerMapping;

@AutoConfiguration(after = SysLogAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({HandlerMapping.class, ServletRequestAttributes.class,
        HttpServletRequest.class, HttpServletResponse.class})
@ConditionalOnBean({ISysLogRecordService.class, SysLogRecorder.class})
public class SysLogWebAutoConfiguration {

    @Bean
    SysLogAspect sysLogAspect(SysLogRecorder recorder, ObjectProvider<LoginUserIdProvider> loginUserIdProvider) {
        return new SysLogAspect(recorder, loginUserIdProvider.getIfAvailable());
    }
}
