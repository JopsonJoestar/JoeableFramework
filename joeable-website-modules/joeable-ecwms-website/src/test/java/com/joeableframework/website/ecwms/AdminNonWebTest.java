package com.joeableframework.website.ecwms;

import com.joeableframework.admin.common.config.AdminAutoConfiguration;
import com.joeableframework.admin.common.config.AdminSecurityAutoConfiguration;
import com.joeableframework.admin.common.constant.AdminLoginProperties;
import com.joeableframework.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.system.facade.ILoginFacade;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore;
import com.joeableframework.security.config.SecurityAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.assertj.core.api.Assertions.assertThat;

@SpringJUnitConfig({AdminAutoConfiguration.class, SecurityAutoConfiguration.class, AdminSecurityAutoConfiguration.class})
class AdminNonWebTest {

    @Test
    void skipsAdminOutsideServletApplications(@Autowired ApplicationContext context) {
        assertThat(context.getBeansOfType(AdminAutoConfiguration.class)).isEmpty();
        assertThat(context.getBeansOfType(AdminSecurityAutoConfiguration.class)).isEmpty();
        assertThat(context.getBeansOfType(AdminLoginProperties.class)).isEmpty();
        assertThat(context.getBeansOfType(SysUserMapper.class)).isEmpty();
        assertThat(context.getBeansOfType(SysUserConvert.class)).isEmpty();
        assertThat(context.getBeansOfType(ISysUserService.class)).isEmpty();
        assertThat(context.getBeansOfType(ILoginFacade.class)).isEmpty();
        assertThat(context.getBeansOfType(LoginCredentialStore.class)).isEmpty();
        assertThat(context.getBeansOfType(AuthenticationManager.class)).isEmpty();
        assertThat(context.getBeansOfType(SecurityFilterChain.class)).isEmpty();
    }
}
