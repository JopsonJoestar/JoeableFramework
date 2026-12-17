package com.joeableframework.admin.system;

import com.joeableframework.admin.common.constant.AdminLoginProperties;
import com.joeableframework.admin.common.enums.LoginEventTypeEnum;
import com.joeableframework.admin.common.enums.LoginReasonEnum;
import com.joeableframework.admin.modules.logging.convert.SysLoginLogConvert;
import com.joeableframework.admin.modules.logging.domain.entity.SysLoginLog;
import com.joeableframework.admin.modules.logging.filter.TraceIdFilter;
import com.joeableframework.admin.modules.logging.recorder.SysLoginLogRecorder;
import com.joeableframework.admin.modules.logging.service.ISysLoginLogService;
import com.joeableframework.admin.modules.rights.convert.SysRightsConvert;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.service.ISysRoleAuthService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.system.audit.LoginAuditAdvice;
import com.joeableframework.admin.modules.system.controller.LoginController;
import com.joeableframework.admin.modules.system.convert.LoginAuditConvert;
import com.joeableframework.admin.modules.system.domain.audit.LoginAuditContext;
import com.joeableframework.admin.modules.system.domain.session.LoginSession;
import com.joeableframework.admin.modules.system.domain.session.LoginTicket;
import com.joeableframework.admin.modules.system.facade.ILoginFacade;
import com.joeableframework.admin.modules.system.facade.impl.LoginFacade;
import com.joeableframework.admin.modules.system.security.LoginUserDetailsService;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore.SessionRevocation;
import com.joeableframework.core.exception.ServiceUnavailableException;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import org.apache.ibatis.exceptions.TooManyResultsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.TransactionSystemException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.RejectedExecutionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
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

    private final AdminLoginProperties properties = new AdminLoginProperties();
    private final ISysUserService sysUserService = mock(ISysUserService.class);
    private final ISysRightsService sysRightsService = mock(ISysRightsService.class);
    private final LoginCredentialStore loginCredentialStore = mock(LoginCredentialStore.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final JsonMapper json = JsonMapper.builder().build();
    private final ISysLoginLogService logService = mock(ISysLoginLogService.class);
    private final List<SysLoginLog> logs = new ArrayList<>();
    private ILoginFacade loginFacade;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        var provider = new DaoAuthenticationProvider(new LoginUserDetailsService(sysUserService));
        provider.setPasswordEncoder(encoder);
        loginFacade = new LoginFacade(new ProviderManager(provider), sysUserService, sysRightsService, mock(ISysResService.class),
                mock(ISysRoleAuthService.class), mock(SysRightsConvert.class), loginCredentialStore, properties,
                Mappers.getMapper(LoginAuditConvert.class));
        when(logService.save(any(SysLoginLog.class))).thenAnswer(call -> logs.add(call.getArgument(0)));
        mvc = standaloneSetup(new LoginController(loginFacade))
                .addFilters(new TraceIdFilter())
                .setControllerAdvice(new GlobalExceptionHandler(), auditAdvice(Runnable::run))
                .build();
    }

    @Test
    void signsInWithSingleRightsAndRecordsLogin() throws Exception {
        String sysUserCode = "  Account  ";
        var account = stubAccount(sysUserCode);
        when(sysUserService.clearPasswordFailures(account)).thenReturn(true);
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

        assertThat(logs).singleElement().satisfies(entry -> {
            assertThat(entry.getLoginEventType()).isEqualTo(LoginEventTypeEnum.LOGIN_SUCCESS);
            assertThat(entry.getReason()).isEqualTo(LoginReasonEnum.AUTHENTICATED);
            assertThat(entry.getResultCode()).isZero();
            assertThat(entry.getLoginTime()).isNotNull();
            assertThat(entry.getLoginIp()).isEqualTo("127.0.0.1");
            assertThat(entry.getSysRightsId()).isEqualTo("rights-1");
            assertThat(entry.getSysOrgCode()).isEqualTo("fixture-org");
            assertThat(entry.getSysRoleName()).isEqualTo("Fixture Role");
            assertThat(entry.getTraceId()).matches("[a-f0-9]{32}");
            assertThat(entry.getBrowser()).isEqualTo("Edge 132.1");
            assertThat(entry.getOperatingSystem()).isEqualTo("Windows");
            assertThat(json.writeValueAsString(entry)).doesNotContain(PASSWORD, "fixture-token", "private-agent", account.getSysUserPwd());
        });
        verify(sysUserService, times(2)).getBySysUserCode(sysUserCode);
        var writes = inOrder(sysUserService, loginCredentialStore);
        writes.verify(sysUserService).clearPasswordFailures(account);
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
        assertThat(logs).extracting(SysLoginLog::getReason).containsExactly(LoginReasonEnum.ACCOUNT_NOT_FOUND);
        assertThat(logs.getFirst().getSysUserCode()).isEqualTo("unknown");
        verify(sysUserService, never()).updateLoginFailuresById(any(), anyInt(), any(), any());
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
        assertThat(logs).extracting(SysLoginLog::getReason).containsExactly(LoginReasonEnum.SYSTEM_ERROR);
    }

    @Test
    void exchangesTicketForSessionOnce() throws Exception {
        var account = stubAccount("account");
        when(sysUserService.clearPasswordFailures(account)).thenReturn(true);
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

        assertThat(logs).isEmpty();
        var confirmation = Map.of("loginTicket", TICKET, "sysRightsId", "rights-2");
        signIn(confirmation).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.accessToken").value("fixture-token"));
        signIn(confirmation).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
        assertThat(logs).extracting(SysLoginLog::getReason)
                .containsExactly(LoginReasonEnum.AUTHENTICATED, LoginReasonEnum.INVALID_TICKET);
        assertThat(logs.getFirst().getSysRightsId()).isEqualTo("rights-2");
        assertThat(json.writeValueAsString(logs)).doesNotContain(TICKET, "fixture-token");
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
        assertThat(logs).extracting(SysLoginLog::getReason).containsExactly(LoginReasonEnum.INVALID_RIGHTS);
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
        assertThat(logs).extracting(SysLoginLog::getReason).containsExactly(LoginReasonEnum.ACCOUNT_LOCKED);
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
        assertThat(logs).extracting(SysLoginLog::getReason).containsExactly(LoginReasonEnum.VERSION_CONFLICT);
        assertThat(logs.getFirst().getResultCode()).isEqualTo(4001);
    }

    @Test
    void rejectsLockedAccountWithoutCountingAnotherFailure() throws Exception {
        var account = stubAccount("account");
        account.setLoginLockedUntil(LocalDateTime.now(ZoneOffset.UTC).plusMinutes(10));

        signIn(Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));

        assertThat(logs).extracting(SysLoginLog::getReason).containsExactly(LoginReasonEnum.ACCOUNT_LOCKED);
        verify(sysUserService, never()).updateLoginFailuresById(any(), anyInt(), any(), any());
        verify(sysUserService, never()).clearPasswordFailures(any());
        verifyNoInteractions(sysRightsService, loginCredentialStore);
    }

    @Test
    void locksOnFifthFailureAndRestartsAfterLockOrWindowExpires() {
        var user = stubPasswordFailureUpdates();
        LocalDateTime before = LocalDateTime.now(ZoneOffset.UTC);
        assertThat(loginFacade.recordPasswordFailure(user)).isTrue();
        LocalDateTime start = user.getLoginFailStart();
        assertThat(start).isBetween(before, LocalDateTime.now(ZoneOffset.UTC));
        assertThat(user.getLoginFailCount()).isEqualTo(1);
        for (int attempt = 2; attempt <= 5; attempt++) {
            assertThat(user.getLoginLockedUntil()).isNull();
            assertThat(loginFacade.recordPasswordFailure(user)).isTrue();
            assertThat(user.getLoginFailCount()).isEqualTo(attempt);
            assertThat(user.getLoginFailStart()).isEqualTo(start);
        }
        assertThat(user.getLoginLockedUntil()).isBetween(before.plusMinutes(30),
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(30));

        user.setLoginLockedUntil(before.minusSeconds(1));
        assertThat(loginFacade.recordPasswordFailure(user)).isTrue();
        assertThat(user.getLoginFailCount()).isEqualTo(1);
        assertThat(user.getLoginLockedUntil()).isNull();

        user.setLoginFailStart(before.minusMinutes(15));
        assertThat(loginFacade.recordPasswordFailure(user)).isTrue();
        assertThat(user.getLoginFailCount()).isEqualTo(1);
        assertThat(user.getLoginFailStart()).isAfterOrEqualTo(before);
    }

    @Test
    void appliesConfiguredFailureWindowThresholdAndLockDuration() {
        properties.setFailureWindow(Duration.ofMinutes(1));
        properties.setFailureThreshold(2);
        properties.setLockDuration(Duration.ofMinutes(3));
        var user = stubPasswordFailureUpdates();
        LocalDateTime before = LocalDateTime.now(ZoneOffset.UTC);
        user.setLoginFailStart(before.minusMinutes(2));
        user.setLoginFailCount(1);

        assertThat(loginFacade.recordPasswordFailure(user)).isTrue();
        assertThat(user.getLoginLockedUntil()).isNull();
        assertThat(loginFacade.recordPasswordFailure(user)).isTrue();
        assertThat(user.getLoginLockedUntil()).isBetween(before.plusMinutes(3),
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(3));
    }

    @Test
    void skipsUnusableAccountsAndDoesNotExtendAnActiveLock() {
        assertThat(loginFacade.recordPasswordFailure(null)).isTrue();
        var user = new SysUser();
        user.setEnabled(true);
        assertThat(loginFacade.recordPasswordFailure(user)).isTrue();
        user.setSysUserPwd("fixture-hash");
        user.setEnabled(false);
        assertThat(loginFacade.recordPasswordFailure(user)).isTrue();
        user.setEnabled(true);
        user.setLoginLockedUntil(LocalDateTime.now(ZoneOffset.UTC).plusMinutes(1));
        assertThat(loginFacade.recordPasswordFailure(user)).isTrue();
        verifyNoInteractions(sysUserService);
    }

    @Test
    void retriesPasswordFailureWithLatestAccountAfterVersionConflict() throws Exception {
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
        assertThat(logs).extracting(SysLoginLog::getReason).containsExactly(LoginReasonEnum.INVALID_PASSWORD);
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

        verify(sysUserService).clearPasswordFailures(staleAccount);
        verify(sysUserService).updateLoginFailuresById(eq(latestAccount), eq(1), any(LocalDateTime.class), isNull());
        verifyNoInteractions(sysRightsService, loginCredentialStore);
    }

    @Test
    void lastLoginVersionConflictDoesNotIssueACredential() throws Exception {
        var account = stubAccount("account");
        when(sysUserService.clearPasswordFailures(account)).thenReturn(true);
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

        verify(sysUserService, times(5)).clearPasswordFailures(account);
        verifyNoInteractions(sysRightsService, loginCredentialStore);
        assertThat(logs).extracting(SysLoginLog::getReason).containsExactly(LoginReasonEnum.VERSION_CONFLICT);
    }

    @Test
    void acceptsExistingPasswordsShorterThanTheCreationMinimum() throws Exception {
        var account = stubAccount("account");
        account.setSysUserPwd(encoder.encode("short"));
        when(sysUserService.clearPasswordFailures(account)).thenReturn(true);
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
        assertThat(logs).isEmpty();
        verifyNoInteractions(sysUserService, sysRightsService, loginCredentialStore);
    }

    @Test
    void reportsCredentialStoreFailureWhenIssuingSession() throws Exception {
        var account = stubAccount("account");
        when(sysUserService.clearPasswordFailures(account)).thenReturn(true);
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
        assertThat(logs).extracting(SysLoginLog::getReason).containsExactly(LoginReasonEnum.STORAGE_UNAVAILABLE);
    }

    @Test
    void signsOutIdempotentlyAndReportsStorageFailure() throws Exception {
        when(sysRightsService.getBySysUserIdAndSysRightsId(USER_ID, "rights-1"))
                .thenThrow(new IllegalStateException("identity lookup unavailable"));
        when(loginCredentialStore.revokeSession(null)).thenReturn(new SessionRevocation(false, null));
        when(loginCredentialStore.revokeSession("fixture-token"))
                .thenReturn(new SessionRevocation(true, new LoginSession(USER_ID, "rights-1")),
                        new SessionRevocation(true, null))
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
        assertThat(logs).extracting(SysLoginLog::getLoginEventType).containsExactly(LoginEventTypeEnum.LOGOUT);
        assertThat(logs.getFirst().getSysUserId()).isEqualTo(USER_ID);
        assertThat(logs.getFirst().getSysRightsId()).isEqualTo("rights-1");
        assertThat(logs.getFirst().getReason()).isEqualTo(LoginReasonEnum.SIGNED_OUT);
        verify(loginCredentialStore, times(3)).revokeSession("fixture-token");
    }

    @Test
    void distinguishesDisabledAndMissingIdentityWithoutChangingLoginErrors() throws Exception {
        var account = stubAccount("account");
        account.setEnabled(false);
        var credentials = Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD);
        signIn(credentials).andExpect(jsonPath("$.code").value(4001));
        account.setEnabled(true);
        when(sysUserService.clearPasswordFailures(account)).thenReturn(true);
        signIn(credentials).andExpect(jsonPath("$.code").value(4003));
        assertThat(logs).extracting(SysLoginLog::getReason)
                .containsExactly(LoginReasonEnum.ACCOUNT_DISABLED, LoginReasonEnum.NO_RIGHTS);
    }

    @Test
    void recordsOnlyTheFinalFailureWhenTheTransactionCannotCommit() throws Exception {
        ILoginFacade facade = mock(ILoginFacade.class);
        when(facade.doLogin(any(), any())).thenAnswer(call -> {
            LoginAuditContext audit = call.getArgument(1);
            audit.setSysUserId(USER_ID);
            audit.setSysRightsId("rights-1");
            throw new TransactionSystemException("commit failed");
        });
        mvc = standaloneSetup(new LoginController(facade))
                .setControllerAdvice(new GlobalExceptionHandler(), auditAdvice(Runnable::run))
                .build();
        signIn(Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD))
                .andExpect(jsonPath("$.code").value(5199));
        assertThat(logs).singleElement().satisfies(entry -> {
            assertThat(entry.getLoginEventType()).isEqualTo(LoginEventTypeEnum.LOGIN_FAILURE);
            assertThat(entry.getReason()).isEqualTo(LoginReasonEnum.SYSTEM_ERROR);
            assertThat(entry.getResultCode()).isEqualTo(5199);
        });
    }

    @Test
    void ignoresRejectedTasksAndWriteFailuresAfterSuccessfulLogin() throws Exception {
        var account = stubAccount("account");
        when(sysUserService.clearPasswordFailures(account)).thenReturn(true);
        when(sysRightsService.listBySysUserId(USER_ID)).thenReturn(List.of(rightsDetail("rights-1")));
        when(sysUserService.updateLastLoginById(eq(account), any(), any())).thenReturn(true);
        when(loginCredentialStore.issueSession(USER_ID, "rights-1")).thenReturn("token");
        var credentials = Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD);
        doThrow(new IllegalStateException("write failure"))
                .when(logService).save(any(SysLoginLog.class));
        signIn(credentials).andExpect(jsonPath("$.data.accessToken").value("token"));
        verify(logService).save(any(SysLoginLog.class));
        TaskExecutor full = task -> {
            throw new RejectedExecutionException();
        };
        mvc = standaloneSetup(new LoginController(loginFacade))
                .setControllerAdvice(auditAdvice(full)).build();
        signIn(credentials).andExpect(jsonPath("$.data.accessToken").value("token"));
        verify(logService, times(1)).save(any(SysLoginLog.class));
    }

    private LoginAuditAdvice auditAdvice(TaskExecutor executor) {
        var recorder = new SysLoginLogRecorder(executor, logService, Mappers.getMapper(SysLoginLogConvert.class));
        return new LoginAuditAdvice(recorder);
    }

    private ResultActions signIn(Map<String, String> fields) throws Exception {
        return mvc.perform(post("/system/login/sign-in").contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.USER_AGENT, "Windows private-agent Chrome/131.0 Edg/132.1")
                .content(json.writeValueAsString(fields)));
    }

    private SysUser stubPasswordFailureUpdates() {
        var user = new SysUser();
        user.setEnabled(true);
        user.setSysUserPwd("fixture-hash");
        // 将本次写入的状态作为下一次验密时读到的账号数据。
        when(sysUserService.updateLoginFailuresById(eq(user), anyInt(), any(), any())).thenAnswer(call -> {
            user.setLoginFailCount(call.getArgument(1));
            user.setLoginFailStart(call.getArgument(2));
            user.setLoginLockedUntil(call.getArgument(3));
            return true;
        });
        return user;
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
