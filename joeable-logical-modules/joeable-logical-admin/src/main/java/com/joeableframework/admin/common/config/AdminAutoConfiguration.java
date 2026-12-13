package com.joeableframework.admin.common.config;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.common.constant.AdminLoginProperties;
import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;

@AutoConfiguration(after = MybatisPlusAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(AdminLoginProperties.class)
@ComponentScan(AdminConstant.MODULES_PACKAGE)
@MapperScan(basePackages = AdminConstant.MODULES_PACKAGE, annotationClass = Mapper.class)
public class AdminAutoConfiguration {
}
