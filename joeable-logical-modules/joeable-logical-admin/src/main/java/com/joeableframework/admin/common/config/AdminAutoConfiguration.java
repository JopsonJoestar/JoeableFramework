package com.joeableframework.admin.common.config;

import com.joeableframework.admin.common.constant.AdminLoginProperties;
import com.joeableframework.admin.modules.rights.controller.SysUserController;
import com.joeableframework.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.admin.modules.rights.facade.impl.SysUserFacade;
import com.joeableframework.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.rights.service.impl.SysRightsService;
import com.joeableframework.admin.modules.rights.service.impl.SysUserService;
import com.joeableframework.admin.modules.system.controller.LoginController;
import com.joeableframework.admin.modules.system.controller.LoginExceptionHandler;
import com.joeableframework.admin.modules.system.facade.impl.LoginFacade;
import com.joeableframework.admin.modules.system.security.LoginUserDetailsService;
import com.joeableframework.admin.modules.system.session.LoginSessionStore;
import org.apache.ibatis.annotations.Mapper;
import org.mapstruct.factory.Mappers;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.password.PasswordEncoder;

@AutoConfiguration(afterName = "com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration")
@MapperScan(basePackageClasses = SysUserMapper.class, annotationClass = Mapper.class)
@EnableConfigurationProperties(AdminLoginProperties.class)
@Import({SysUserController.class, SysUserFacade.class, SysUserService.class, SysRightsService.class,
        LoginController.class, LoginExceptionHandler.class, LoginSessionStore.class})
public class AdminAutoConfiguration {

    @Bean
    SysUserConvert sysUserConvert() {
        return Mappers.getMapper(SysUserConvert.class);
    }

    @Bean
    LoginFacade loginFacade(ISysUserService sysUserService, ISysRightsService sysRightsService,
                            LoginSessionStore loginSessionStore, AdminLoginProperties properties,
                            PasswordEncoder passwordEncoder) {
        var provider = new DaoAuthenticationProvider(new LoginUserDetailsService(sysUserService));
        provider.setPasswordEncoder(passwordEncoder);
        return new LoginFacade(new ProviderManager(provider), sysUserService, sysRightsService, loginSessionStore, properties);
    }
}
