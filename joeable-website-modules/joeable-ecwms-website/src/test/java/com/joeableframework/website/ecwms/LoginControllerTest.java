package com.joeableframework.website.ecwms;

import com.joeableframework.admin.common.constant.AdminLoginProperties;
import com.joeableframework.admin.modules.rights.convert.SysRightsConvert;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.system.controller.LoginController;
import com.joeableframework.admin.modules.system.domain.session.LoginTicket;
import com.joeableframework.admin.modules.system.facade.impl.LoginFacade;
import com.joeableframework.admin.modules.system.security.LoginUserDetailsService;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore;
import com.joeableframework.core.exception.ServiceUnavailableException;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import org.apache.ibatis.exceptions.TooManyResultsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.only;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class LoginControllerTest {

    private static final String USER_ID = "user-1";
    private static final String PASSWORD = " fixture-login-password ";
    private static final String TICKET = "fixture-ticket";

    private final ISysUserService sysUserService = mock(ISysUserService.class);
    private final ISysRightsService sysRightsService = mock(ISysRightsService.class);
    private final LoginCredentialStore loginCredentialStore = mock(LoginCredentialStore.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final JsonMapper json = JsonMapper.builder().build();
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        var provider = new DaoAuthenticationProvider(new LoginUserDetailsService(sysUserService));
        provider.setPasswordEncoder(encoder);
        var facade = new LoginFacade(new ProviderManager(provider), sysUserService, sysRightsService, mock(ISysResService.class),
                mock(SysRightsConvert.class), loginCredentialStore, new AdminLoginProperties());
        mvc = standaloneSetup(new LoginController(facade))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void signsInWithSingleRightsAndRecordsLogin() throws Exception {
        String sysUserCode = "  Account  ";
        var account = stubAccount(sysUserCode);
        when(sysUserService.updateLoginFailuresById(account, 0, null, null)).thenReturn(true);
        when(sysUserService.updateLastLoginById(eq(account), any(LocalDateTime.class), eq("127.0.0.1"))).thenReturn(true);
        when(sysRightsService.listBySysUserId(USER_ID)).thenReturn(List.of(rightsDetail("rights-1")));
        when(loginCredentialStore.issueSession(USER_ID, "rights-1")).thenReturn("fixture-token");

        signIn(Map.of("sysUserCode", sysUserCode, "sysUserPwd", PASSWORD))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.data.status").value("AUTHENTICATED"))
                .andExpect(jsonPath("$.data.accessToken").value("fixture-token"))
                .andExpect(jsonPath("$.data.expiresIn").value(28800))
                .andExpect(jsonPath("$.data.loginTicket").doesNotExist());

        verify(sysUserService, times(2)).getBySysUserCode(sysUserCode);
        var writes = inOrder(sysUserService, loginCredentialStore);
        writes.verify(sysUserService).updateLoginFailuresById(account, 0, null, null);
        writes.verify(sysUserService).updateLastLoginById(eq(account), any(LocalDateTime.class), eq("127.0.0.1"));
        writes.verify(loginCredentialStore).issueSession(USER_ID, "rights-1");
    }

    @Test
    void rejectsUnknownAccountWithoutIssuingCredentials() throws Exception {
        when(sysUserService.getBySysUserCode("unknown")).thenReturn(Optional.empty());

        signIn(Map.of("sysUserCode", "unknown", "sysUserPwd", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4001))
                .andExpect(jsonPath("$.data").doesNotExist());
        verifyNoInteractions(sysRightsService, loginCredentialStore);
    }

    @Test
    void reportsDuplicateAccountsBeforeAuthentication() throws Exception {
        when(sysUserService.getBySysUserCode("account")).thenThrow(new TooManyResultsException("Duplicate user code"));

        signIn(Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(5199))
                .andExpect(jsonPath("$.data").doesNotExist());
        verify(sysUserService, only()).getBySysUserCode("account");
        verifyNoInteractions(sysRightsService, loginCredentialStore);
    }

    @Test
    void exchangesTicketForSessionOnce() throws Exception {
        var account = stubAccount("account");
        when(sysUserService.updateLoginFailuresById(account, 0, null, null)).thenReturn(true);
        var choices = List.of(rightsDetail("rights-1"), rightsDetail("rights-2"));
        when(sysRightsService.listBySysUserId(USER_ID)).thenReturn(choices);
        when(sysRightsService.getBySysUserIdAndSysRightsId(USER_ID, "rights-2")).thenReturn(Optional.of(choices.get(1)));
        when(loginCredentialStore.issueTicket(USER_ID, Set.of("rights-1", "rights-2"))).thenReturn(TICKET);
        when(loginCredentialStore.getTicket(TICKET)).thenReturn(Optional.of(
                new LoginTicket(USER_ID, Set.of("rights-1", "rights-2"))));
        when(loginCredentialStore.consumeTicket(TICKET)).thenReturn(true, false);
        when(loginCredentialStore.issueSession(USER_ID, "rights-2")).thenReturn("fixture-token");
        when(sysUserService.getOptById(USER_ID)).thenReturn(Optional.of(account));
        when(sysUserService.updateLastLoginById(eq(account), any(LocalDateTime.class), eq("127.0.0.1"))).thenReturn(true);

        signIn(Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("SELECT_RIGHTS"))
                .andExpect(jsonPath("$.data.loginTicket").value(TICKET))
                .andExpect(jsonPath("$.data.rightsOptions[1].sysRightsId").value("rights-2"))
                .andExpect(jsonPath("$.data.rightsOptions[1].sysUserId").value(USER_ID))
                .andExpect(jsonPath("$.data.rightsOptions[1].sysUserCode").value("account"))
                .andExpect(jsonPath("$.data.rightsOptions[1].sysUserName").value("Fixture Account"))
                .andExpect(jsonPath("$.data.rightsOptions[1].sysRoleId").value("role-1"))
                .andExpect(jsonPath("$.data.rightsOptions[1].sysRoleCode").value("fixture-role"))
                .andExpect(jsonPath("$.data.rightsOptions[1].sysRoleName").value("Fixture Role"))
                .andExpect(jsonPath("$.data.rightsOptions[1].sysOrgId").value("org-1"))
                .andExpect(jsonPath("$.data.rightsOptions[1].sysOrgCode").value("fixture-org"))
                .andExpect(jsonPath("$.data.rightsOptions[1].sysOrgName").value("Fixture Org"))
                .andExpect(jsonPath("$.data.accessToken").doesNotExist());
        verify(sysUserService, never()).updateLastLoginById(any(), any(), any());

        var confirmation = Map.of("loginTicket", TICKET, "sysRightsId", "rights-2");
        signIn(confirmation).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.accessToken").value("fixture-token"));
        signIn(confirmation).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
        verify(loginCredentialStore).issueSession(USER_ID, "rights-2");
    }

    @Test
    void rejectsTicketForRightsThatAreNoLongerEnabled() throws Exception {
        var account = stubAccount("account");
        when(sysUserService.getOptById(USER_ID)).thenReturn(Optional.of(account));
        when(loginCredentialStore.getTicket(TICKET)).thenReturn(Optional.of(new LoginTicket(USER_ID, Set.of("rights-1"))));
        when(loginCredentialStore.consumeTicket(TICKET)).thenReturn(true);
        when(sysRightsService.getBySysUserIdAndSysRightsId(USER_ID, "rights-1")).thenReturn(Optional.empty());

        signIn(Map.of("loginTicket", TICKET, "sysRightsId", "rights-1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4003));
        verify(loginCredentialStore, never()).issueSession(any(), any());
    }

    @Test
    void consumesTicketWhenAccountIsLockedAtConfirmation() throws Exception {
        var account = stubAccount("account");
        account.setLoginLockedUntil(LocalDateTime.now(ZoneOffset.UTC).plusMinutes(10));
        when(sysUserService.getOptById(USER_ID)).thenReturn(Optional.of(account));
        when(loginCredentialStore.getTicket(TICKET)).thenReturn(Optional.of(new LoginTicket(USER_ID, Set.of("rights-1"))));
        when(loginCredentialStore.consumeTicket(TICKET)).thenReturn(true);

        signIn(Map.of("loginTicket", TICKET, "sysRightsId", "rights-1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
        verify(loginCredentialStore).consumeTicket(TICKET);
        verify(loginCredentialStore, never()).issueSession(any(), any());
        verifyNoInteractions(sysRightsService);
    }

    @Test
    void consumesTicketWithoutIssuingSessionOnVersionConflict() throws Exception {
        var account = stubAccount("account");
        when(sysUserService.getOptById(USER_ID)).thenReturn(Optional.of(account));
        when(loginCredentialStore.getTicket(TICKET)).thenReturn(Optional.of(new LoginTicket(USER_ID, Set.of("rights-1"))));
        when(loginCredentialStore.consumeTicket(TICKET)).thenReturn(true);
        when(sysRightsService.getBySysUserIdAndSysRightsId(USER_ID, "rights-1")).thenReturn(Optional.of(rightsDetail("rights-1")));

        signIn(Map.of("loginTicket", TICKET, "sysRightsId", "rights-1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));

        var writes = inOrder(loginCredentialStore, sysUserService);
        writes.verify(loginCredentialStore).consumeTicket(TICKET);
        writes.verify(sysUserService).updateLastLoginById(eq(account), any(LocalDateTime.class), eq("127.0.0.1"));
        verify(loginCredentialStore, never()).issueSession(any(), any());
    }

    @Test
    void locksOnFifthPasswordFailureAndRestartsAfterExpiry() throws Exception {
        var account = stubAccount("account");
        doAnswer(invocation -> {
            account.setLoginFailCount(invocation.getArgument(1));
            account.setLoginFailStart(invocation.getArgument(2));
            account.setLoginLockedUntil(invocation.getArgument(3));
            return true;
        }).when(sysUserService).updateLoginFailuresById(eq(account), anyInt(),
                nullable(LocalDateTime.class), nullable(LocalDateTime.class));

        var wrongPassword = Map.of("sysUserCode", "account", "sysUserPwd", "wrong-password");
        for (int attempt = 1; attempt <= 5; attempt++) {
            signIn(wrongPassword).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
            assertThat(account.getLoginFailCount()).isEqualTo(attempt);
        }
        LocalDateTime lockedUntil = account.getLoginLockedUntil();
        assertThat(lockedUntil).isAfter(LocalDateTime.now(ZoneOffset.UTC));

        signIn(Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD)).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4001));
        assertThat(account.getLoginLockedUntil()).isEqualTo(lockedUntil);
        account.setLoginLockedUntil(LocalDateTime.now(ZoneOffset.UTC).minusSeconds(1));
        signIn(wrongPassword).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
        assertThat(account.getLoginFailCount()).isEqualTo(1);
        assertThat(account.getLoginLockedUntil()).isNull();
        verifyNoInteractions(sysRightsService, loginCredentialStore);
    }

    @Test
    void recalculatesPasswordFailuresAfterVersionConflict() throws Exception {
        LocalDateTime start = LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1);
        var staleAccount = stubAccount("account");
        staleAccount.setLoginFailStart(start);
        staleAccount.setLoginFailCount(3);
        var latestAccount = stubAccount("account");
        latestAccount.setVersion(1L);
        latestAccount.setLoginFailStart(start);
        latestAccount.setLoginFailCount(4);
        when(sysUserService.getBySysUserCode("account")).thenReturn(
                Optional.of(staleAccount), Optional.of(staleAccount), Optional.of(latestAccount));
        when(sysUserService.updateLoginFailuresById(eq(latestAccount), eq(5), eq(start), any(LocalDateTime.class)))
                .thenReturn(true);

        signIn(Map.of("sysUserCode", "account", "sysUserPwd", "wrong-password"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));

        var writes = inOrder(sysUserService);
        writes.verify(sysUserService).updateLoginFailuresById(staleAccount, 4, start, null);
        writes.verify(sysUserService).updateLoginFailuresById(eq(latestAccount), eq(5), eq(start), any(LocalDateTime.class));
        verifyNoInteractions(sysRightsService, loginCredentialStore);
    }

    @Test
    void rechecksPasswordAfterConcurrentReset() throws Exception {
        var staleAccount = stubAccount("account");
        var latestAccount = stubAccount("account");
        latestAccount.setVersion(1L);
        latestAccount.setSysUserPwd(encoder.encode("new-fixture-password"));
        when(sysUserService.getBySysUserCode("account")).thenReturn(
                Optional.of(staleAccount), Optional.of(staleAccount), Optional.of(latestAccount));
        when(sysUserService.updateLoginFailuresById(eq(latestAccount), eq(1), any(LocalDateTime.class), isNull()))
                .thenReturn(true);

        signIn(Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));

        verify(sysUserService).updateLoginFailuresById(staleAccount, 0, null, null);
        verify(sysUserService).updateLoginFailuresById(eq(latestAccount), eq(1), any(LocalDateTime.class), isNull());
        verifyNoInteractions(sysRightsService, loginCredentialStore);
    }

    @Test
    void lastLoginVersionConflictDoesNotIssueACredential() throws Exception {
        var account = stubAccount("account");
        when(sysUserService.updateLoginFailuresById(account, 0, null, null)).thenReturn(true);
        when(sysRightsService.listBySysUserId(USER_ID)).thenReturn(List.of(rightsDetail("rights-1")));

        signIn(Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4103));

        verify(sysUserService).updateLastLoginById(eq(account), any(LocalDateTime.class), eq("127.0.0.1"));
        verifyNoInteractions(loginCredentialStore);
    }

    @Test
    void reportsConflictWhenAllFiveVersionUpdatesMiss() throws Exception {
        var account = stubAccount("account");

        signIn(Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4103));

        verify(sysUserService, times(5)).updateLoginFailuresById(account, 0, null, null);
        verifyNoInteractions(sysRightsService, loginCredentialStore);
    }

    @Test
    void acceptsExistingPasswordsShorterThanTheCreationMinimum() throws Exception {
        var account = stubAccount("account");
        account.setSysUserPwd(encoder.encode("short"));
        when(sysUserService.updateLoginFailuresById(account, 0, null, null)).thenReturn(true);
        when(sysUserService.updateLastLoginById(eq(account), any(LocalDateTime.class), eq("127.0.0.1"))).thenReturn(true);
        when(sysRightsService.listBySysUserId(USER_ID)).thenReturn(List.of(rightsDetail("rights-1")));
        when(loginCredentialStore.issueSession(USER_ID, "rights-1")).thenReturn("fixture-token");
        signIn(Map.of("sysUserCode", "account", "sysUserPwd", "short"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("AUTHENTICATED"));
    }

    @Test
    void rejectsInvalidLoginFields() throws Exception {
        signIn(Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD, "sysRightsId", "rights-1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.data.errors[0].field").value(nullValue()))
                .andExpect(content().string(not(containsString(PASSWORD))));
        signIn(Map.of("loginTicket", "secret-ticket"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4000)).andExpect(jsonPath("$.data.errors[0].field").value("sysRightsId"))
                .andExpect(content().string(not(containsString("secret-ticket"))));
        signIn(Map.of("sysUserCode", "account", "sysUserPwd", "密".repeat(25)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4000)).andExpect(jsonPath("$.data.errors[0].field").value("sysUserPwd"));
        signIn(Map.of("sysUserCode", "  ", "sysUserPwd", PASSWORD))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000));
        signIn(Map.of("sysUserCode", " " + "a".repeat(49) + " ", "sysUserPwd", PASSWORD))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000));
        verifyNoInteractions(sysUserService, sysRightsService, loginCredentialStore);
    }

    @Test
    void reportsCredentialStoreFailureWhenIssuingSession() throws Exception {
        var account = stubAccount("account");
        when(sysUserService.updateLoginFailuresById(account, 0, null, null)).thenReturn(true);
        when(sysRightsService.listBySysUserId(USER_ID)).thenReturn(List.of(rightsDetail("rights-1")));
        when(sysUserService.updateLastLoginById(eq(account), any(LocalDateTime.class), any())).thenReturn(true);
        when(loginCredentialStore.issueSession(USER_ID, "rights-1"))
                .thenThrow(new ServiceUnavailableException("test storage failure"));

        signIn(Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.code").value(5003))
                .andExpect(jsonPath("$.message").value("服务暂不可用"))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void signsOutIdempotentlyAndReportsStorageFailure() throws Exception {
        when(loginCredentialStore.revokeSession("fixture-token")).thenReturn(true, true)
                .thenThrow(new ServiceUnavailableException("test storage failure"));
        mvc.perform(post("/system/login/sign-out"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
        var request = post("/system/login/sign-out").header(HttpHeaders.AUTHORIZATION, "bearer fixture-token");
        mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        mvc.perform(request).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.code").value(5003))
                .andExpect(jsonPath("$.message").value("服务暂不可用"));
        verify(loginCredentialStore, times(3)).revokeSession("fixture-token");
    }

    private ResultActions signIn(Map<String, String> fields) throws Exception {
        return mvc.perform(post("/system/login/sign-in").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(fields)));
    }

    private SysUser stubAccount(String sysUserCode) {
        var account = new SysUser();
        account.setSysUserId(USER_ID);
        account.setSysUserCode(sysUserCode);
        account.setSysUserName("Fixture Account");
        account.setSysUserPwd(encoder.encode(PASSWORD));
        account.setEnabled(true);
        account.setVersion(0L);
        when(sysUserService.getBySysUserCode(sysUserCode)).thenReturn(Optional.of(account));
        return account;
    }

    private static SysRightsDetail rightsDetail(String sysRightsId) {
        var detail = new SysRightsDetail();
        detail.setSysRightsId(sysRightsId);
        detail.setSysUserId(USER_ID);
        detail.setSysUserCode("account");
        detail.setSysUserName("Fixture Account");
        detail.setSysRoleId("role-1");
        detail.setSysRoleCode("fixture-role");
        detail.setSysRoleName("Fixture Role");
        detail.setSysOrgId("org-1");
        detail.setSysOrgCode("fixture-org");
        detail.setSysOrgName("Fixture Org");
        return detail;
    }
}
