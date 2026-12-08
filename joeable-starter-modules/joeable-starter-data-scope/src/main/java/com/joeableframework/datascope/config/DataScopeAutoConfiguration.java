package com.joeableframework.datascope.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import com.joeableframework.datascope.aop.DataScopeAdvisor;
import com.joeableframework.datascope.aop.DataScopeContext;
import com.joeableframework.datascope.authorization.DataScopeProvider;
import com.joeableframework.datascope.interceptor.DataScopeInnerInterceptor;
import org.springframework.aop.Advisor;
import org.springframework.aop.framework.AopInfrastructureBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

import java.util.ArrayList;
import java.util.List;

@AutoConfiguration("joeableDataScopeAutoConfiguration")
public class DataScopeAutoConfiguration {

    @Bean
    DataScopeContext joeableDataScopeContext() {
        return new DataScopeContext();
    }

    @Bean
    Advisor joeableDataScopeAdvisor(DataScopeContext context) {
        return new DataScopeAdvisor(context);
    }

    @Bean
    DataScopeInnerInterceptor joeableDataScopeInnerInterceptor(
            DataScopeContext context, ObjectProvider<DataScopeProvider> provider) {
        return new DataScopeInnerInterceptor(context, provider);
    }

    @Bean
    static InterceptorRegistration joeableDataScopeInterceptorRegistration(
            ObjectProvider<DataScopeInnerInterceptor> interceptorProvider) {
        return new InterceptorRegistration(interceptorProvider);
    }

    private record InterceptorRegistration(ObjectProvider<DataScopeInnerInterceptor> interceptorProvider)
            implements BeanPostProcessor, AopInfrastructureBean {

        @Override
        public Object postProcessAfterInitialization(Object bean, String beanName) {
            if (bean instanceof MybatisPlusInterceptor interceptor) {
                List<InnerInterceptor> chain = new ArrayList<>(interceptor.getInterceptors());
                chain.removeIf(DataScopeInnerInterceptor.class::isInstance);
                chain.addFirst(interceptorProvider.getObject());
                interceptor.setInterceptors(chain);
            }
            return bean;
        }
    }
}
