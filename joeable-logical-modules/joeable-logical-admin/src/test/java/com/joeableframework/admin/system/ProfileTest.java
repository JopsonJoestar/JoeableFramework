package com.joeableframework.admin.system;

import cn.hutool.core.io.IORuntimeException;
import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.modules.basedata.convert.SysFileConvert;
import com.joeableframework.admin.modules.basedata.file.SysFileUploader;
import com.joeableframework.admin.modules.rights.facade.ISysUserAvatarFacade;
import com.joeableframework.admin.modules.rights.credential.AccountCredentialRevoker;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.event.SysUserDisplayChanged;
import com.joeableframework.admin.modules.rights.handler.RightsExceptionHandler;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.system.controller.ProfileController;
import com.joeableframework.admin.modules.system.convert.ProfileConvert;
import com.joeableframework.admin.modules.system.domain.dto.param.ProfileChangePwdParam;
import com.joeableframework.admin.modules.system.facade.ILoginFacade;
import com.joeableframework.admin.modules.system.facade.IProfileFacade;
import com.joeableframework.admin.modules.system.facade.impl.ProfileFacade;
import com.joeableframework.admin.modules.system.security.LoginUserDetailsService;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.security.principal.LoginUserDetails;
import org.dromara.x.file.storage.core.FileInfo;
import org.dromara.x.file.storage.core.FileStorageService;
import org.dromara.x.file.storage.core.exception.FileStorageRuntimeException;
import org.dromara.x.file.storage.core.upload.UploadPretreatment;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.imageio.ImageIO;
import javax.sql.DataSource;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.sql.Connection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class ProfileTest {

    private final ISysUserService users = mock(ISysUserService.class);
    private final ILoginFacade loginFacade = mock(ILoginFacade.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final AccountCredentialRevoker credentials = mock(AccountCredentialRevoker.class);
    private final FileStorageService storage = mock(FileStorageService.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final SysUser account = new SysUser();
    private ProfileFacade facade;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        var loginUser = LoginUserDetails.forSession("me", "staff", "Member", "id", "org", "001", "Org",
                Set.of(), "role", "STAFF", "Role", Set.of());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(loginUser, null, loginUser.getAuthorities()));
        account.setSysUserId("me");
        account.setSysUserCode("staff");
        account.setSysUserName("Member");
        account.setEnabled(true);
        account.setAvatarFileId("old");
        account.setLoginFailCount(0);
        account.setSysUserPwd(encoder.encode("short"));
        when(users.getOptById("me")).thenReturn(Optional.of(account));
        when(users.getBySysUserCode("staff")).thenReturn(Optional.of(account));
        var provider = new DaoAuthenticationProvider(new LoginUserDetailsService(users));
        provider.setPasswordEncoder(encoder);
        facade = new ProfileFacade(users, Mappers.getMapper(ProfileConvert.class), mock(ISysUserAvatarFacade.class),
                new SysFileUploader(storage, Mappers.getMapper(SysFileConvert.class)), loginFacade, new ProviderManager(provider), encoder, credentials, events);
        mvc = standaloneSetup(new ProfileController(facade))
                .setControllerAdvice(new RightsExceptionHandler(), new GlobalExceptionHandler()).build();
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void returnsOnlyTheFivePersonalProfileFields() throws Exception {
        account.setSysUserMobile("13800000001");
        account.setSysUserEmail("staff@example.com");

        mvc.perform(get("/system/profile/detail"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.length()").value(5))
                .andExpect(jsonPath("$.data.sysUserCode").value("staff"))
                .andExpect(jsonPath("$.data.sysUserName").value("Member"))
                .andExpect(jsonPath("$.data.sysUserMobile").value("13800000001"))
                .andExpect(jsonPath("$.data.sysUserEmail").value("staff@example.com"))
                .andExpect(jsonPath("$.data.avatarFileId").value("old"));
    }

    @Test
    void validatesAndUpdatesOnlyPersonalFields() throws Exception {
        mvc.perform(post("/system/profile/update").contentType("application/json")
                        .content("""
                                {"sysUserName":" ","sysUserEmail":"invalid"}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.data.errors.length()").value(2));
        verifyNoInteractions(users);
        when(users.updateProfileById(account, "New", null, null)).thenReturn(true);
        mvc.perform(post("/system/profile/update").contentType("application/json")
                        .content("""
                                {"sysUserName":"New","sysUserMobile":null,"sysUserEmail":null}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        verify(users).updateProfileById(account, "New", null, null);
        verify(events).publishEvent(new SysUserDisplayChanged("me"));
    }

    @Test
    void checksPasswordPolicyBeforeAuthentication() throws Exception {
        for (String json : List.of("""
                {"oldPassword":"short","newPassword":"1234567"}
                """, """
                {"oldPassword":"%s","newPassword":"joeable@123"}
                """.formatted("x".repeat(73)))) {
            mvc.perform(post("/system/profile/change-pwd").contentType("application/json").content(json))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                    .andExpect(content().string(not(containsString("1234567"))));
        }
        verifyNoInteractions(users, loginFacade, credentials);
    }

    @Test
    void failedVerificationRecordsTheFailureAndKeepsTheSession() throws Exception {
        when(loginFacade.recordPasswordFailure(account)).thenReturn(true);
        mvc.perform(post("/system/profile/change-pwd").contentType("application/json")
                        .content("""
                                {"oldPassword":"incorrect","newPassword":"joeable@123"}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.data.errors[0].field").value("oldPassword"))
                .andExpect(content().string(not(containsString("incorrect"))))
                .andExpect(content().string(not(containsString("joeable@123"))));
        verify(loginFacade).recordPasswordFailure(account);
        verify(users, never()).clearPasswordFailures(any());
        verify(users, never()).updatePwdHashById(any(), any());
        verifyNoInteractions(credentials);
    }

    @Test
    void reportsFailureStateConflictsWithoutRevokingTheSession() throws Exception {
        account.setLoginFailCount(1);
        when(loginFacade.recordPasswordFailure(account)).thenReturn(false);
        when(users.updatePwdHashById(eq(account), any())).thenReturn(true);
        when(users.clearPasswordFailures(account)).thenReturn(false);

        for (var oldPassword : List.of("incorrect", "short")) {
            mvc.perform(post("/system/profile/change-pwd").contentType("application/json").content("""
                            {"oldPassword":"%s","newPassword":"new-fixture-password"}
                            """.formatted(oldPassword)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4103));
        }
        var writes = inOrder(loginFacade, users);
        writes.verify(loginFacade).recordPasswordFailure(account);
        writes.verify(users).updatePwdHashById(eq(account), any());
        writes.verify(users).clearPasswordFailures(account);
        verifyNoInteractions(credentials);
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableTransactionManagement
    static class TransactionConfig {
    }

    @Test
    void commitsWrongPasswordCountButRollsBackPasswordChangeOnClearConflict() throws Exception {
        var connection = mock(Connection.class);
        var dataSource = mock(DataSource.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        when(loginFacade.recordPasswordFailure(account)).thenReturn(true);
        when(users.updatePwdHashById(eq(account), any())).thenReturn(true);
        when(users.clearPasswordFailures(account)).thenReturn(false);

        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(TransactionConfig.class);
            context.registerBean(DataSourceTransactionManager.class, () -> new DataSourceTransactionManager(dataSource));
            context.registerBean(ProfileFacade.class, () -> facade);
            context.refresh();
            var profile = context.getBean(IProfileFacade.class);
            var param = new ProfileChangePwdParam();
            param.setNewPassword("new-fixture-password");
            param.setOldPassword("incorrect");
            assertThat(profile.doChangePwd(param).getCode()).isEqualTo(4000);

            account.setLoginFailCount(1);
            param.setOldPassword("short");
            assertThatThrownBy(() -> profile.doChangePwd(param))
                    .isInstanceOfSatisfying(BusinessException.class, error -> assertThat(error.getCode()).isEqualTo(4103));
        }
        var writes = inOrder(loginFacade, users, connection);
        writes.verify(loginFacade).recordPasswordFailure(account);
        writes.verify(connection).commit();
        writes.verify(users).updatePwdHashById(eq(account), any());
        writes.verify(users).clearPasswordFailures(account);
        writes.verify(connection).rollback();
        verifyNoInteractions(credentials);
    }

    @Test
    void verifiesLegacyPasswordAndRevokesAllCredentialsOnlyAfterSuccessfulWrite() throws Exception {
        account.setLoginFailCount(1);
        when(users.clearPasswordFailures(account)).thenReturn(true);
        when(users.updatePwdHashById(eq(account), any())).thenReturn(false, true);
        for (int code : List.of(4103, 0)) {
            mvc.perform(post("/system/profile/change-pwd").contentType("application/json").content("""
                            {"oldPassword":"short","newPassword":"joeable@123"}
                            """))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(code));
            if (code != 0) verifyNoInteractions(credentials);
        }
        verify(users, times(2)).updatePwdHashById(eq(account), argThat(hash -> encoder.matches("joeable@123", hash)));
        var writes = inOrder(users, credentials);
        writes.verify(users).clearPasswordFailures(account);
        writes.verify(credentials).revokeAllByUserId("me");
    }

    @Test
    void refusesInvalidPngAndChecksDimensionsBeforeWriting() throws Exception {
        var cases = Map.of(4120, new byte[0], 4013, new byte[1_048_577], 4121, new byte[]{1, 2}, 4000, png(255));
        for (var invalid : cases.entrySet()) {
            mvc.perform(multipart("/system/profile/upload-avatar")
                            .file(new MockMultipartFile("file", "image.png", "image/png", invalid.getValue())))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(invalid.getKey()));
        }
        mvc.perform(multipart("/system/profile/upload-avatar")
                        .file(new MockMultipartFile("file", "image.jpg", "image/jpeg", png(256))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4121));
        verifyNoInteractions(users, storage);
    }

    @Test
    void reencodesPngAndOnlyReplacesOrClearsTheCurrentUsersReference() throws Exception {
        var upload = mock(UploadPretreatment.class);
        var bytes = ArgumentCaptor.forClass(byte[].class);
        when(storage.of(bytes.capture(), eq("avatar.png"), eq("image/png"), any())).thenReturn(upload);
        when(storage.getAspectList()).thenReturn(new java.util.concurrent.CopyOnWriteArrayList<>());
        when(upload.setPath(AdminConstant.AVATAR_PATH)).thenReturn(upload);
        when(upload.upload(any(), any(), any())).thenReturn(new FileInfo().setId("fresh"));
        when(users.updateAvatarById(account, "fresh")).thenReturn(true);
        var input = new ByteArrayOutputStream();
        input.write(png(256));
        input.write(new byte[]{1, 2, 3});
        mvc.perform(multipart("/system/profile/upload-avatar")
                        .file(new MockMultipartFile("file", "arbitrary.png", "image/png", input.toByteArray())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").value("fresh"));
        assertThat(bytes.getValue().length).isLessThan(input.size());
        assertThat(ImageIO.read(new ByteArrayInputStream(bytes.getValue())).getWidth()).isEqualTo(256);
        when(users.updateAvatarById(account, null)).thenReturn(true);
        mvc.perform(post("/system/profile/reset-avatar")).andExpect(jsonPath("$.code").value(0));
        verify(users).updateAvatarById(account, null);
        verify(storage, never()).delete(any(FileInfo.class));
    }

    @Test
    void distinguishesRecordLockContentionFromStorageFailure() throws Exception {
        var upload = mock(UploadPretreatment.class);
        when(storage.of(any(byte[].class), eq("avatar.png"), eq("image/png"), any())).thenReturn(upload);
        when(storage.getAspectList()).thenReturn(new java.util.concurrent.CopyOnWriteArrayList<>());
        when(upload.setPath(AdminConstant.AVATAR_PATH)).thenReturn(upload);
        when(upload.upload(any(), any(), any())).thenThrow(new CannotAcquireLockException("record locked"))
                .thenThrow(new IORuntimeException("Read-only file system"))
                .thenThrow(FileStorageRuntimeException.class)
                .thenReturn(null, new FileInfo());
        for (int code : List.of(4109, 5105, 5105, 5105, 5105)) {
            mvc.perform(multipart("/system/profile/upload-avatar")
                            .file(new MockMultipartFile("file", "image.png", "image/png", png(256))))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(code));
        }
        verify(users, never()).updateAvatarById(any(), any());
    }

    @Test
    void failsWhenTheCurrentAccountCannotBeLinkedToTheNewAvatar() throws Exception {
        var upload = mock(UploadPretreatment.class);
        when(storage.of(any(byte[].class), eq("avatar.png"), eq("image/png"), any())).thenReturn(upload);
        when(storage.getAspectList()).thenReturn(new java.util.concurrent.CopyOnWriteArrayList<>());
        when(upload.setPath(AdminConstant.AVATAR_PATH)).thenReturn(upload);
        when(upload.upload(any(), any(), any())).thenReturn(new FileInfo().setId("fresh"));
        when(users.updateAvatarById(account, "fresh")).thenReturn(false);

        mvc.perform(multipart("/system/profile/upload-avatar")
                        .file(new MockMultipartFile("file", "image.png", "image/png", png(256))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4103));

        verify(users).updateAvatarById(account, "fresh");
        verify(storage, never()).delete(any(FileInfo.class));
    }

    private byte[] png(int width) throws Exception {
        var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, 256, BufferedImage.TYPE_INT_RGB), "png", output);
        return output.toByteArray();
    }
}
