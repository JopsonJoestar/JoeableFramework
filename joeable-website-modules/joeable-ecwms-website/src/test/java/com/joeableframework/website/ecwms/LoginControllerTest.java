package com.joeableframework.website.ecwms;

import com.joeableframework.admin.common.constant.AdminLoginProperties;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.system.controller.LoginController;
import com.joeableframework.admin.modules.system.facade.impl.LoginFacade;
import com.joeableframework.admin.modules.system.handler.LoginExceptionHandler;
import com.joeableframework.admin.modules.system.security.LoginUserDetailsService;
import com.joeableframework.admin.modules.system.session.LoginSessionStore;
import com.joeableframework.admin.modules.system.session.LoginSessionUnavailableException;
import com.joeableframework.core.handler.GlobalExceptionHandler;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class LoginControllerTest {

    private static final String USER_ID = "user-1";
    private static final String PASSWORD = " fixture-login-password ";
    private static final String TICKET = "fixture-ticket";

    private final ISysUserService users = mock(ISysUserService.class);
    private final ISysRightsService rights = mock(ISysRightsService.class);
    private final LoginSessionStore sessions = mock(LoginSessionStore.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final JsonMapper json = JsonMapper.builder().build();
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        var provider = new DaoAuthenticationProvider(new LoginUserDetailsService(users));
        provider.setPasswordEncoder(encoder);
        var facade = new LoginFacade(new ProviderManager(provider), users, rights, sessions, new AdminLoginProperties());
        mvc = standaloneSetup(new LoginController(facade))
                .setControllerAdvice(new LoginExceptionHandler(), new GlobalExceptionHandler())
                .build();
    }

    @Test
    void signsInWithSingleRightsAndRecordsLogin() throws Exception {
        String sysUserCode = "  Account  ";
        var account = stubAccount(sysUserCode);
        when(users.updateLoginFailuresById(account, 0, null, null)).thenReturn(true);
        when(users.updateLastLoginById(eq(account), any(LocalDateTime.class), eq("127.0.0.1"))).thenReturn(true);
        when(rights.listBySysUserId(USER_ID)).thenReturn(List.of(rightsDetail("rights-1")));
        when(sessions.issueSession(USER_ID, "rights-1")).thenReturn("fixture-token");

        signIn(Map.of("sysUserCode", sysUserCode, "sysUserPwd", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.data.status").value("AUTHENTICATED"))
                .andExpect(jsonPath("$.data.accessToken").value("fixture-token"))
                .andExpect(jsonPath("$.data.expiresIn").value(28800))
                .andExpect(jsonPath("$.data.loginTicket").doesNotExist());

        verify(users, times(2)).getBySysUserCode(sysUserCode);
        var writes = inOrder(users, sessions);
        writes.verify(users).updateLoginFailuresById(account, 0, null, null);
        writes.verify(users).updateLastLoginById(eq(account), any(LocalDateTime.class), eq("127.0.0.1"));
        writes.verify(sessions).issueSession(USER_ID, "rights-1");
    }

    @Test
    void exchangesTicketForSessionOnce() throws Exception {
        var account = stubAccount("account");
        when(users.updateLoginFailuresById(account, 0, null, null)).thenReturn(true);
        var choices = List.of(rightsDetail("rights-1"), rightsDetail("rights-2"));
        when(rights.listBySysUserId(USER_ID)).thenReturn(choices);
        when(rights.getBySysUserIdAndSysRightsId(USER_ID, "rights-2")).thenReturn(Optional.of(choices.get(1)));
        when(sessions.issueTicket(USER_ID, Set.of("rights-1", "rights-2"))).thenReturn(TICKET);
        when(sessions.getTicket(TICKET)).thenReturn(Optional.of(
                new LoginSessionStore.LoginTicket(USER_ID, Set.of("rights-1", "rights-2"))));
        when(sessions.consumeTicket(TICKET)).thenReturn(true, false);
        when(sessions.issueSession(USER_ID, "rights-2")).thenReturn("fixture-token");
        when(users.getOptById(USER_ID)).thenReturn(Optional.of(account));
        when(users.updateLastLoginById(eq(account), any(LocalDateTime.class), eq("127.0.0.1"))).thenReturn(true);

        signIn(Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD))
                .andExpect(status().isOk())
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
        verify(users, never()).updateLastLoginById(any(), any(), any());

        var confirmation = Map.of("loginTicket", TICKET, "sysRightsId", "rights-2");
        signIn(confirmation).andExpect(status().isOk()).andExpect(jsonPath("$.data.accessToken").value("fixture-token"));
        signIn(confirmation).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(2000));
        verify(sessions).issueSession(USER_ID, "rights-2");
    }

    @Test
    void rejectsTicketForRightsThatAreNoLongerEnabled() throws Exception {
        var account = stubAccount("account");
        when(users.getOptById(USER_ID)).thenReturn(Optional.of(account));
        when(sessions.getTicket(TICKET)).thenReturn(Optional.of(new LoginSessionStore.LoginTicket(USER_ID, Set.of("rights-1"))));
        when(sessions.consumeTicket(TICKET)).thenReturn(true);
        when(rights.getBySysUserIdAndSysRightsId(USER_ID, "rights-1")).thenReturn(Optional.empty());

        signIn(Map.of("loginTicket", TICKET, "sysRightsId", "rights-1"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(2001));
        verify(sessions, never()).issueSession(any(), any());
    }

    @Test
    void consumesTicketWhenAccountIsLockedAtConfirmation() throws Exception {
        var account = stubAccount("account");
        account.setLoginLockedUntil(LocalDateTime.now(ZoneOffset.UTC).plusMinutes(10));
        when(users.getOptById(USER_ID)).thenReturn(Optional.of(account));
        when(sessions.getTicket(TICKET)).thenReturn(Optional.of(new LoginSessionStore.LoginTicket(USER_ID, Set.of("rights-1"))));
        when(sessions.consumeTicket(TICKET)).thenReturn(true);

        signIn(Map.of("loginTicket", TICKET, "sysRightsId", "rights-1"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(2000));
        verify(sessions).consumeTicket(TICKET);
        verify(sessions, never()).issueSession(any(), any());
        verifyNoInteractions(rights);
    }

    @Test
    void consumesTicketWithoutIssuingSessionOnVersionConflict() throws Exception {
        var account = stubAccount("account");
        when(users.getOptById(USER_ID)).thenReturn(Optional.of(account));
        when(sessions.getTicket(TICKET)).thenReturn(Optional.of(new LoginSessionStore.LoginTicket(USER_ID, Set.of("rights-1"))));
        when(sessions.consumeTicket(TICKET)).thenReturn(true);
        when(rights.getBySysUserIdAndSysRightsId(USER_ID, "rights-1")).thenReturn(Optional.of(rightsDetail("rights-1")));

        signIn(Map.of("loginTicket", TICKET, "sysRightsId", "rights-1"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(2000));

        var writes = inOrder(sessions, users);
        writes.verify(sessions).consumeTicket(TICKET);
        writes.verify(users).updateLastLoginById(eq(account), any(LocalDateTime.class), eq("127.0.0.1"));
        verify(sessions, never()).issueSession(any(), any());
    }

    @Test
    void locksOnFifthPasswordFailureAndRestartsAfterExpiry() throws Exception {
        var account = stubAccount("account");
        doAnswer(invocation -> {
            account.setLoginFailCount(invocation.getArgument(1));
            account.setLoginFailStart(invocation.getArgument(2));
            account.setLoginLockedUntil(invocation.getArgument(3));
            return true;
        }).when(users).updateLoginFailuresById(eq(account), anyInt(),
                nullable(LocalDateTime.class), nullable(LocalDateTime.class));

        var wrongPassword = Map.of("sysUserCode", "account", "sysUserPwd", "wrong-password");
        for (int attempt = 1; attempt <= 5; attempt++) {
            signIn(wrongPassword).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(2000));
            assertThat(account.getLoginFailCount()).isEqualTo(attempt);
        }
        LocalDateTime lockedUntil = account.getLoginLockedUntil();
        assertThat(lockedUntil).isAfter(LocalDateTime.now(ZoneOffset.UTC));

        signIn(Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD)).andExpect(status().isUnauthorized());
        assertThat(account.getLoginLockedUntil()).isEqualTo(lockedUntil);
        account.setLoginLockedUntil(LocalDateTime.now(ZoneOffset.UTC).minusSeconds(1));
        signIn(wrongPassword).andExpect(status().isUnauthorized());
        assertThat(account.getLoginFailCount()).isEqualTo(1);
        assertThat(account.getLoginLockedUntil()).isNull();
        verifyNoInteractions(rights, sessions);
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
        when(users.getBySysUserCode("account")).thenReturn(
                Optional.of(staleAccount), Optional.of(staleAccount), Optional.of(latestAccount));
        when(users.updateLoginFailuresById(eq(latestAccount), eq(5), eq(start), any(LocalDateTime.class)))
                .thenReturn(true);

        signIn(Map.of("sysUserCode", "account", "sysUserPwd", "wrong-password"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(2000));

        var writes = inOrder(users);
        writes.verify(users).updateLoginFailuresById(staleAccount, 4, start, null);
        writes.verify(users).updateLoginFailuresById(eq(latestAccount), eq(5), eq(start), any(LocalDateTime.class));
        verifyNoInteractions(rights, sessions);
    }

    @Test
    void rechecksPasswordAfterConcurrentReset() throws Exception {
        var staleAccount = stubAccount("account");
        var latestAccount = stubAccount("account");
        latestAccount.setVersion(1L);
        latestAccount.setSysUserPwd(encoder.encode("new-fixture-password"));
        when(users.getBySysUserCode("account")).thenReturn(
                Optional.of(staleAccount), Optional.of(staleAccount), Optional.of(latestAccount));
        when(users.updateLoginFailuresById(eq(latestAccount), eq(1), any(LocalDateTime.class), isNull()))
                .thenReturn(true);

        signIn(Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(2000));

        verify(users).updateLoginFailuresById(staleAccount, 0, null, null);
        verify(users).updateLoginFailuresById(eq(latestAccount), eq(1), any(LocalDateTime.class), isNull());
        verifyNoInteractions(rights, sessions);
    }

    @Test
    void reportsConflictWhenAllFiveVersionUpdatesMiss() throws Exception {
        var account = stubAccount("account");

        signIn(Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(3002));

        verify(users, times(5)).updateLoginFailuresById(account, 0, null, null);
        verifyNoInteractions(rights, sessions);
    }

    @Test
    void rejectsInvalidLoginFields() throws Exception {
        signIn(Map.of("sysUserCode", "account", "sysUserPwd", PASSWORD, "sysRightsId", "rights-1"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1000));
        signIn(Map.of("sysUserCode", "account", "sysUserPwd", "密".repeat(25)))
                .andExpect(status().isBadRequest());
        signIn(Map.of("sysUserCode", "  ", "sysUserPwd", PASSWORD))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1000));
        signIn(Map.of("sysUserCode", " " + "a".repeat(49) + " ", "sysUserPwd", PASSWORD))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1000));
        verifyNoInteractions(users, rights, sessions);
    }

    @Test
    void signsOutIdempotentlyAndReportsStorageFailure() throws Exception {
        when(sessions.revokeSession("fixture-token")).thenReturn(true, true)
                .thenThrow(new LoginSessionUnavailableException("test storage failure"));
        mvc.perform(post("/system/login/sign-out"))
                .andExpect(status().isUnauthorized());
        var request = post("/system/login/sign-out").header(HttpHeaders.AUTHORIZATION, "bearer fixture-token");
        mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        mvc.perform(request).andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value(5001));
        verify(sessions, times(3)).revokeSession("fixture-token");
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
        when(users.getBySysUserCode(sysUserCode)).thenReturn(Optional.of(account));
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
