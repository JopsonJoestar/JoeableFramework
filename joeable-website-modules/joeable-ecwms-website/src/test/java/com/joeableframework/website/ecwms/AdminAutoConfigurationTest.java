package com.joeableframework.website.ecwms;

import com.alibaba.druid.spring.boot4.autoconfigure.DruidDataSourceAutoConfigure;
import com.joeableframework.admin.common.constant.AdminLoginProperties;
import com.joeableframework.admin.modules.basedata.controller.SysDictController;
import com.joeableframework.admin.modules.basedata.controller.SysDictItemController;
import com.joeableframework.admin.modules.basedata.convert.SysDictConvert;
import com.joeableframework.admin.modules.basedata.convert.SysDictItemConvert;
import com.joeableframework.admin.modules.basedata.dict.SysDictEnumRegistry;
import com.joeableframework.admin.modules.basedata.facade.ISysDictFacade;
import com.joeableframework.admin.modules.basedata.facade.ISysDictItemFacade;
import com.joeableframework.admin.modules.basedata.mapper.SysDictItemMapper;
import com.joeableframework.admin.modules.basedata.mapper.SysDictMapper;
import com.joeableframework.admin.modules.basedata.service.ISysDictItemService;
import com.joeableframework.admin.modules.basedata.service.ISysDictService;
import com.joeableframework.admin.modules.rights.controller.SysOrgController;
import com.joeableframework.admin.modules.rights.controller.SysResController;
import com.joeableframework.admin.modules.rights.controller.SysRightsController;
import com.joeableframework.admin.modules.rights.controller.SysRoleAuthController;
import com.joeableframework.admin.modules.rights.controller.SysRoleController;
import com.joeableframework.admin.modules.rights.controller.SysUserController;
import com.joeableframework.admin.modules.rights.convert.SysOrgConvert;
import com.joeableframework.admin.modules.rights.convert.SysResConvert;
import com.joeableframework.admin.modules.rights.convert.SysRightsConvert;
import com.joeableframework.admin.modules.rights.convert.SysRoleConvert;
import com.joeableframework.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.admin.modules.rights.facade.ISysOrgFacade;
import com.joeableframework.admin.modules.rights.facade.ISysResFacade;
import com.joeableframework.admin.modules.rights.facade.ISysRightsFacade;
import com.joeableframework.admin.modules.rights.facade.ISysRoleAuthFacade;
import com.joeableframework.admin.modules.rights.facade.ISysRoleFacade;
import com.joeableframework.admin.modules.rights.facade.ISysUserFacade;
import com.joeableframework.admin.modules.rights.handler.RightsExceptionHandler;
import com.joeableframework.admin.modules.rights.mapper.SysOrgMapper;
import com.joeableframework.admin.modules.rights.mapper.SysResMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRightsExtraMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRightsMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRoleAuthMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRoleMapper;
import com.joeableframework.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.admin.modules.rights.service.ISysOrgService;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.service.ISysRightsExtraService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.ISysRoleAuthService;
import com.joeableframework.admin.modules.rights.service.ISysRoleService;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.system.controller.LoginController;
import com.joeableframework.admin.modules.system.facade.ILoginFacade;
import com.joeableframework.admin.modules.system.security.BearerTokenAuthenticationProvider;
import com.joeableframework.admin.modules.system.security.LoginUserDetailsService;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import jakarta.validation.Validator;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mybatis.spring.mapper.MapperFactoryBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.stereotype.Component;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;

import javax.sql.DataSource;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

@SpringJUnitWebConfig(AdminAutoConfigurationTest.TestConfiguration.class)
@MockitoBean(types = LettuceConnectionFactory.class)
class AdminAutoConfigurationTest {

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = {DruidDataSourceAutoConfigure.class, DataSourceAutoConfiguration.class})
    static class TestConfiguration {

        @Bean
        DataSource dataSource() {
            return mock(DataSource.class);
        }
    }

    @Test
    void discoversAdminComponentsOnce(@Autowired ApplicationContext context) {
        for (Class<?> type : List.of(SysDictController.class, SysDictItemController.class, SysDictEnumRegistry.class,
                ISysDictFacade.class, ISysDictItemFacade.class, ISysDictService.class, ISysDictItemService.class,
                AdminLoginProperties.class, LoginController.class, ILoginFacade.class,
                LoginUserDetailsService.class, LoginCredentialStore.class, GlobalExceptionHandler.class,
                RightsExceptionHandler.class, ISysRightsExtraService.class,
                SysUserController.class, ISysUserFacade.class, ISysUserService.class,
                SysOrgController.class, ISysOrgFacade.class, ISysOrgService.class,
                SysRoleController.class, ISysRoleFacade.class, ISysRoleService.class,
                SysRoleAuthController.class, ISysRoleAuthFacade.class, ISysRoleAuthService.class,
                SysRightsController.class, ISysRightsFacade.class, ISysRightsService.class,
                SysResController.class, ISysResFacade.class, ISysResService.class)) {
            assertThat(context.getBeanNamesForType(type)).as(type.getSimpleName()).hasSize(1);
        }
        assertThat(context.getBeansOfType(BearerTokenAuthenticationProvider.class)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"failureWindow", "lockDuration", "ticketTtl", "sessionTtl"})
    void validatesEachLoginDuration(String field, @Autowired Validator validator) {
        for (Duration value : Arrays.asList(null, Duration.ofMillis(-1), Duration.ZERO, Duration.ofMillis(999))) {
            assertThat(validator.validateValue(AdminLoginProperties.class, field, value))
                    .as("%s = %s", field, value).singleElement().satisfies(violation -> {
                        assertThat(violation.getPropertyPath().toString()).isEqualTo(field);
                        assertThat(violation.getMessage()).isEqualTo("登录相关时长必须至少为一秒");
                    });
        }
        assertThat(validator.validateValue(AdminLoginProperties.class, field, Duration.ofSeconds(1))).isEmpty();
    }

    @Test
    void separatesMyBatisMappersFromMapStructConverters(@Autowired ApplicationContext context,
                                                       @Autowired SqlSessionFactory sqlSessionFactory) {
        var configuration = sqlSessionFactory.getConfiguration();
        for (Class<?> type : List.of(SysDictMapper.class, SysDictItemMapper.class,
                SysOrgMapper.class, SysResMapper.class, SysRightsExtraMapper.class,
                SysRightsMapper.class, SysRoleAuthMapper.class, SysRoleMapper.class, SysUserMapper.class)) {
            String[] names = context.getBeanNamesForType(type);
            assertThat(names).as(type.getSimpleName()).hasSize(1);
            assertThat(context.getBean("&" + names[0])).isInstanceOf(MapperFactoryBean.class);
            assertThat(configuration.hasMapper(type)).as(type.getSimpleName()).isTrue();
        }
        for (Class<?> type : List.of(SysDictConvert.class, SysDictItemConvert.class,
                SysOrgConvert.class, SysResConvert.class, SysRightsConvert.class,
                SysRoleConvert.class, SysUserConvert.class)) {
            assertThat(context.getBeanNamesForType(type)).as(type.getSimpleName()).hasSize(1);
            assertThat(context.getBean(type).getClass()).hasAnnotation(Component.class);
            assertThat(configuration.hasMapper(type)).as(type.getSimpleName()).isFalse();
        }
    }
}
