package com.joeableframework.mybatisplus.config;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.autoconfigure.MybatisPlusPropertiesCustomizer;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.BlockAttackInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.joeableframework.core.security.LoginUserIdProvider;
import com.joeableframework.mybatisplus.handler.AuditMetaObjectHandler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnSingleCandidate;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;

@AutoConfiguration(value = "joeableMybatisPlusAutoConfiguration",
        after = DataSourceAutoConfiguration.class,
        before = com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration.class)
@ConditionalOnClass(MybatisPlusInterceptor.class)
@ConditionalOnSingleCandidate(DataSource.class)
public class MybatisPlusAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(MybatisPlusInterceptor.class)
    MybatisPlusInterceptor joeableMybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        interceptor.addInnerInterceptor(new BlockAttackInnerInterceptor());

        var pagination = new PaginationInnerInterceptor();
        pagination.setOptimizeJoin(false);
        interceptor.addInnerInterceptor(pagination);
        return interceptor;
    }

    @Bean
    @ConditionalOnMissingBean(MetaObjectHandler.class)
    AuditMetaObjectHandler joeableAuditMetaObjectHandler(
            ObjectProvider<LoginUserIdProvider> loginUserIdProviders) {
        return new AuditMetaObjectHandler(loginUserIdProviders.getIfAvailable());
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    MybatisPlusPropertiesCustomizer joeableMybatisPlusPropertiesCustomizer(Environment environment) {
        Binder binder = Binder.get(environment);
        return properties -> {
            var globalConfig = properties.getGlobalConfig();
            var dbConfig = globalConfig.getDbConfig();
            if (!binder.bind("mybatis-plus.global-config.banner", Boolean.class).isBound()) {
                globalConfig.setBanner(false);
            }
            if (!binder.bind("mybatis-plus.global-config.db-config.id-type", IdType.class).isBound()) {
                dbConfig.setIdType(IdType.ASSIGN_UUID);
            }
            if (!binder.bind("mybatis-plus.global-config.db-config.logic-delete-field", String.class).isBound()) {
                dbConfig.setLogicDeleteField("deleted");
            }
            // 有效记录以 0 参与联合唯一索引，删除后允许相同业务键保留多条历史记录。
            if (!binder.bind("mybatis-plus.global-config.db-config.logic-delete-value", String.class).isBound()) {
                dbConfig.setLogicDeleteValue("NULL");
            }
            if (!binder.bind("mybatis-plus.global-config.db-config.update-strategy", FieldStrategy.class).isBound()) {
                dbConfig.setUpdateStrategy(FieldStrategy.ALWAYS);
            }
        };
    }
}
