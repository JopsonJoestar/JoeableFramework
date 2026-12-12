package com.joeableframework.website.ecwms;

import com.joeableframework.admin.common.config.AdminAutoConfiguration;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.mapper.SysResMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRightsExtraMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRightsMapper;
import com.joeableframework.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.system.session.LoginSessionStore;
import com.joeableframework.admin.modules.system.session.LoginSessionUnavailableException;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.security.LoginUserIdProvider;
import com.joeableframework.security.config.SecurityAutoConfiguration;
import com.joeableframework.security.util.SecurityUtil;
import com.joeableframework.website.ecwms.config.SecurityConfiguration;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitWebConfig
@MockitoBean(types = SysUserMapper.class)
class LoginSecurityTest {

    private static final String DETAIL = "/rights/sys-user/get-by-id?sysUserId=user";
    private static final String PERMISSION = "Admin:Rights:SysUser:GetById";

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import({SecurityConfiguration.class, SecurityAutoConfiguration.class, AdminAutoConfiguration.class})
    static class TestConfiguration {

        @Bean
        JsonMapper jsonMapper() {
            return JsonMapper.builder().build();
        }
    }

    @MockitoBean
    private ISysUserService users;
    @MockitoBean
    private SysRightsMapper rights;
    @MockitoBean
    private SysRightsExtraMapper extra;
    @MockitoBean
    private SysResMapper resources;
    @MockitoBean
    private LoginSessionStore sessions;

    private final SysRightsDetail identity = new SysRightsDetail();
    private final SysUser user = new SysUser();
    private MockMvc mvc;

    @BeforeEach
    void setUp(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
        user.setSysUserId("user");
        user.setSysUserCode("account");
        user.setSysUserName("Fixture");
        user.setEnabled(true);
        identity.setSysUserId(user.getSysUserId());
        identity.setSysUserCode(user.getSysUserCode());
        identity.setSysUserName(user.getSysUserName());
        identity.setSysRightsId("rights");
        identity.setSysRoleId("role");
        identity.setSysRoleCode("STAFF");
        identity.setSysRoleName("Staff");
        identity.setSysOrgId("org");
        identity.setSysOrgCode("001");
        identity.setSysOrgName("Org");
    }

    @AfterEach
    void contextIsCleared() {
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void signsInWithoutReusingBearerAndSignsOutIdempotently(@Autowired PasswordEncoder encoder) throws Exception {
        user.setSysUserPwd(encoder.encode("fixture-password"));
        when(users.getBySysUserCode("account")).thenReturn(Optional.of(user));
        when(users.updateLoginFailuresById(user, 0, null, null)).thenReturn(true);
        when(users.updateLastLoginById(eq(user), any(LocalDateTime.class), anyString())).thenReturn(true);
        when(rights.listBySysUserId("user")).thenReturn(List.of(identity));
        when(sessions.issueSession("user", "rights")).thenReturn("valid");

        mvc.perform(post("/system/login/sign-in").header(HttpHeaders.AUTHORIZATION, "Bearer stale")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sysUserCode":"account","sysUserPwd":"fixture-password"}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.accessToken").value("valid"))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
        verify(sessions, never()).getSession("stale");
        mvc.perform(get(DETAIL)).andExpect(status().isUnauthorized());
        when(sessions.revokeSession("valid")).thenReturn(true);
        var logout = post("/system/login/sign-out").header(HttpHeaders.AUTHORIZATION, "Bearer valid");
        mvc.perform(logout).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        mvc.perform(logout).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        verify(sessions, never()).getSession("valid");
        mvc.perform(post("/system/login/sign-out").header(HttpHeaders.AUTHORIZATION, "Bearer bad token"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(2000));
    }

    @Test
    void challengesMissingMalformedAndUnconfirmedCredentials() throws Exception {
        for (var request : List.of(get(DETAIL), get(DETAIL).param("access_token", "query"),
                get(DETAIL).header(HttpHeaders.AUTHORIZATION, "Basic fixture"),
                get(DETAIL).header(HttpHeaders.AUTHORIZATION, "Bearer invalid syntax"),
                get(DETAIL).header(HttpHeaders.AUTHORIZATION, "Bearer ticket"),
                post("/rights/sys-user/delete-by-id").param("sysUserId", "user"), get("/unlisted"))) {
            mvc.perform(request).andExpect(status().isUnauthorized())
                    .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                    .andExpect(jsonPath("$.code").value(2000));
        }
        verify(sessions).getSession("ticket");
        verify(sessions, never()).getSession("query");
        verifyNoInteractions(users, rights);
    }

    @Test
    void reloadsCurrentRightsAndOrgCodesAndExposesOnlyTheSessionPrincipal(
            @Autowired LoginUserIdProvider audit) throws Exception {
        when(sessions.getSession("valid")).thenReturn(Optional.of(new LoginSessionStore.LoginSession("user", "rights")));
        when(rights.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        when(resources.listPermissionsBySysRoleId(eq("role"), eq(false), anyString(), anyString()))
                .thenReturn(Set.of(PERMISSION)).thenReturn(Set.of(PERMISSION)).thenReturn(Set.of());
        when(extra.listOrgCodesBySysRightsId("rights")).thenReturn(Set.of("002")).thenReturn(Set.of("003"));
        var observed = new ArrayList<Set<String>>();
        when(users.getOptById("user")).thenAnswer(invocation -> {
            var principal = SecurityUtil.requireLoginUser();
            assertThat(principal.getSysRightsId()).isEqualTo("rights");
            assertThat(principal.getSysOrgCode()).isEqualTo("001");
            assertThat(principal.getPassword()).isNull();
            assertThat(SecurityContextHolder.getContext().getAuthentication().getCredentials()).isNull();
            assertThat(audit.getLoginUserId()).contains("user");
            observed.add(principal.getSysOrgCodes());
            return Optional.of(user);
        });

        var request = get(DETAIL).header(HttpHeaders.AUTHORIZATION, "Bearer valid");
        var result = mvc.perform(request).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sysUserId").value("user")).andReturn();
        assertThat(result.getRequest().getSession(false)).isNull();
        assertThat(audit.getLoginUserId()).isEmpty();
        mvc.perform(request).andExpect(status().isOk());
        mvc.perform(request).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(2001));
        assertThat(observed).containsExactly(Set.of("002"), Set.of("003"));
        when(rights.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.empty());
        mvc.perform(request).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(2000));
    }

    @Test
    void pagePermissionDoesNotGrantDetailsOrWrites() throws Exception {
        when(sessions.getSession("valid")).thenReturn(Optional.of(new LoginSessionStore.LoginSession("user", "rights")));
        when(rights.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        when(resources.listPermissionsBySysRoleId(eq("role"), eq(false), anyString(), anyString()))
                .thenReturn(Set.of("Admin:Rights:SysUser:Page"));
        when(users.listPage(any())).thenReturn(new PageResult<>(List.of(user), 1));
        mvc.perform(get("/rights/sys-user/page?page=1&pageSize=10").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1));

        for (var request : List.of(get(DETAIL), post("/rights/sys-user/delete-by-id?sysUserId=user"),
                post("/rights/sys-user/create").content("""
                        {"sysUserCode":"new","sysUserName":"New","sysUserPwd":"fixture-password"}
                        """),
                post("/rights/sys-user/update-by-id").content("""
                        {"sysUserId":"user","sysUserName":"Changed"}
                        """),
                post("/rights/sys-user/enabled").content("""
                        {"sysUserId":"user","enabled":false}
                        """),
                post("/rights/sys-user/reset-pwd").content("""
                        {"sysUserId":"user","sysUserPwd":"fixture-password"}
                        """))) {
            mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer valid").contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(2001));
        }
        verify(users, never()).getOptById(anyString());
        verify(sessions, never()).revokeAllByUserId(anyString());
    }

    @Test
    void allowsAdministratorWithoutAnExplicitGrant() throws Exception {
        identity.setSysRoleCode("ADMINISTRATOR");
        when(users.getOptById("user")).thenReturn(Optional.of(user));
        when(sessions.getSession("valid")).thenReturn(Optional.of(new LoginSessionStore.LoginSession("user", "rights")));
        when(rights.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        mvc.perform(get(DETAIL).header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        verify(resources).listPermissionsBySysRoleId(eq("role"), eq(true), anyString(), anyString());
    }

    @Test
    void reportsSessionStoreFailureBeforeMvcWithoutAChallenge() throws Exception {
        when(sessions.getSession("valid")).thenThrow(new LoginSessionUnavailableException("offline"));
        mvc.perform(get(DETAIL).header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value(5001))
                .andExpect(header().doesNotExist(HttpHeaders.WWW_AUTHENTICATE));
        verifyNoInteractions(users, rights);
    }
}
