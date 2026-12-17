package com.joeableframework.admin.common;

import com.joeableframework.admin.common.config.AdminAutoConfiguration;
import com.joeableframework.admin.common.config.AdminSecurityAutoConfiguration;
import com.joeableframework.admin.common.constant.AdminLoginProperties;
import com.joeableframework.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.admin.modules.rights.credential.AccountCredentialRevoker;
import com.joeableframework.admin.modules.rights.importer.SysResImportPlanner;
import com.joeableframework.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.rights.validation.SysResValidator;
import com.joeableframework.admin.modules.system.audit.LoginAuditAdvice;
import com.joeableframework.admin.modules.system.audit.LoginAuditRecorder;
import com.joeableframework.admin.modules.basedata.file.SysFileUploader;
import com.joeableframework.admin.modules.system.convert.LoginAuditConvert;
import com.joeableframework.admin.modules.system.convert.ProfileConvert;
import com.joeableframework.admin.modules.system.facade.ILoginFacade;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore;
import com.joeableframework.core.logging.ISysLogRecordService;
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
        assertThat(context.getBeansOfType(SysResValidator.class)).isEmpty();
        assertThat(context.getBeansOfType(SysResImportPlanner.class)).isEmpty();
        assertThat(context.getBeansOfType(SysFileUploader.class)).isEmpty();
        assertThat(context.getBeansOfType(ILoginFacade.class)).isEmpty();
        assertThat(context.getBeansOfType(LoginCredentialStore.class)).isEmpty();
        assertThat(context.getBeansOfType(AccountCredentialRevoker.class)).isEmpty();
        assertThat(context.getBeansOfType(LoginAuditAdvice.class)).isEmpty();
        assertThat(context.getBeansOfType(LoginAuditRecorder.class)).isEmpty();
        assertThat(context.getBeansOfType(ISysLogRecordService.class)).isEmpty();
        assertThat(context.containsBean("sysLoginLogExecutor")).isFalse();
        assertThat(context.getBeansOfType(LoginAuditConvert.class)).isEmpty();
        assertThat(context.getBeansOfType(ProfileConvert.class)).isEmpty();
        assertThat(context.getBeansOfType(AuthenticationManager.class)).isEmpty();
        assertThat(context.getBeansOfType(SecurityFilterChain.class)).isEmpty();
    }
}
