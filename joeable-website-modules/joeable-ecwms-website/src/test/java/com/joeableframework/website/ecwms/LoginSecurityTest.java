package com.joeableframework.website.ecwms;

import com.alibaba.druid.spring.boot4.autoconfigure.DruidDataSourceAutoConfigure;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictPageQuery;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysFileRow;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysFileUploadResult;
import com.joeableframework.admin.modules.basedata.facade.ISysDictFacade;
import com.joeableframework.admin.modules.basedata.facade.impl.SysFileFacade;
import com.joeableframework.admin.modules.basedata.mapper.SysDictItemMapper;
import com.joeableframework.admin.modules.basedata.mapper.SysDictMapper;
import com.joeableframework.admin.modules.basedata.mapper.SysFileMapper;
import com.joeableframework.admin.modules.basedata.mapper.SysFilePartMapper;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLogDetail;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLogRow;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLoginLogDetail;
import com.joeableframework.admin.modules.logging.domain.entity.SysLog;
import com.joeableframework.admin.modules.logging.domain.entity.SysLoginLog;
import com.joeableframework.admin.modules.logging.facade.ISysLogFacade;
import com.joeableframework.admin.modules.logging.facade.ISysLoginLogFacade;
import com.joeableframework.admin.modules.logging.filter.TraceIdFilter;
import com.joeableframework.admin.modules.logging.mapper.SysLogMapper;
import com.joeableframework.admin.modules.logging.mapper.SysLoginLogMapper;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.mapper.SysOrgMapper;
import com.joeableframework.admin.modules.rights.mapper.SysResMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRightsExtraMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRightsMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRoleAuthMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRoleMapper;
import com.joeableframework.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.system.domain.session.LoginSession;
import com.joeableframework.admin.modules.system.security.BearerTokenAuthenticationProvider;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore.SessionRevocation;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.ServiceUnavailableException;
import com.joeableframework.core.security.LoginUserIdProvider;
import com.joeableframework.ecwms.modules.cost.facade.ICalculateFacade;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutTaskFacade;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import com.joeableframework.website.ecwms.config.AdminFileAccessAdapter;
import com.joeableframework.website.ecwms.config.EcwmsDirectory;
import com.joeableframework.website.ecwms.config.StaticResourceSecurityConfiguration;
import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitWebConfig(LoginSecurityTest.TestConfiguration.class)
@MockitoBean(types = {SysDictMapper.class, SysDictItemMapper.class, SysFileMapper.class,
        SysFilePartMapper.class, SysUserMapper.class, LettuceConnectionFactory.class})
class LoginSecurityTest {

    private static final List<String> ROOT_IDS = Arrays.stream(SysResTreeEnum.values()).map(SysResTreeEnum::getId).toList();
    private static final String DETAIL = "/rights/sys-user/get-by-id?sysUserId=user";
    private static final String PERMISSION = "Admin:Rights:SysUser:GetById";

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = {DruidDataSourceAutoConfigure.class, DataSourceAutoConfiguration.class})
    @Import({WebsiteController.class, EcwmsDirectory.class, AdminFileAccessAdapter.class})
    static class TestConfiguration {
        @Bean
        DataSource dataSource() throws SQLException {
            var dataSource = mock(DataSource.class);
            when(dataSource.getConnection()).thenAnswer(invocation -> mock(Connection.class));
            return dataSource;
        }
    }

    @RestController
    static class WebsiteController {

        @PostMapping("/inventory/stock")
        String saveStock() {
            return SecurityUtil.requireLoginUser().getSysUserId();
        }

        @GetMapping("/partner/status")
        String status() {
            return "ready";
        }
    }

    @MockitoBean
    private ICalculateFacade calculateFacade;
    @MockitoBean
    private ILocoutTaskFacade locoutTaskFacade;
    @MockitoBean
    private ISysUserService sysUserService;
    @MockitoBean
    private ISysDictFacade sysDictFacade;
    @MockitoBean
    private SysFileFacade sysFileFacade;
    @MockitoBean
    private ISysLoginLogFacade sysLoginLogFacade;
    @MockitoBean
    private SysLoginLogMapper sysLoginLogMapper;
    @MockitoBean
    private ISysLogFacade sysLogFacade;
    @MockitoBean
    private SysLogMapper sysLogMapper;
    @MockitoBean
    private SysRightsMapper sysRightsMapper;
    @MockitoBean
    private SysRightsExtraMapper sysRightsExtraMapper;
    @MockitoBean
    private SysRoleMapper sysRoleMapper;
    @MockitoBean
    private SysOrgMapper sysOrgMapper;
    @MockitoBean
    private SysRoleAuthMapper sysRoleAuthMapper;
    @MockitoBean
    private SysResMapper sysResMapper;
    @MockitoBean
    private LoginCredentialStore loginCredentialStore;
    @MockitoSpyBean
    private PasswordEncoder passwordEncoder;

    private final SysRightsDetail identity = new SysRightsDetail();
    private final SysUser sysUser = new SysUser();
    private MockMvc mvc;

    @BeforeAll
    static void registerProjectionsForMockMappers() {
        // 本测试不启动数据源，Lambda 查询仍需实体字段映射。
        var configuration = new MybatisConfiguration();
        configuration.addMapper(SysResMapper.class);
        configuration.addMapper(SysRightsExtraMapper.class);
        configuration.addMapper(SysRoleAuthMapper.class);
    }

    @BeforeEach
    void setUp(@Autowired WebApplicationContext context) {
        when(sysLoginLogMapper.insert(any(SysLoginLog.class))).thenReturn(1);
        when(sysLogMapper.insert(any(SysLog.class))).thenReturn(1);
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean(TraceIdFilter.class),
                        context.getBean("springSecurityFilterChain", Filter.class)).build();
        sysUser.setSysUserId("user");
        sysUser.setSysUserCode("account");
        sysUser.setSysUserName("Fixture");
        sysUser.setEnabled(true);
        identity.setSysUserId(sysUser.getSysUserId());
        identity.setSysUserCode(sysUser.getSysUserCode());
        identity.setSysUserName(sysUser.getSysUserName());
        identity.setSysRightsId("rights");
        identity.setSysRoleId("role");
        identity.setSysRoleCode("001001");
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
    void discoversOneManagerWithBothProvidersAndTwoChains(@Autowired WebApplicationContext context) {
        assertThat(context.getBeansOfType(AuthenticationManager.class))
                .containsOnlyKeys("loginAuthenticationManager");
        var manager = context.getBean("loginAuthenticationManager", ProviderManager.class);
        assertThat(manager.getProviders()).hasExactlyElementsOfTypes(
                DaoAuthenticationProvider.class, BearerTokenAuthenticationProvider.class);
        assertThat(context.getBeansOfType(SecurityFilterChain.class))
                .containsOnlyKeys("loginFilterChain", "bearerTokenFilterChain");
        assertThat(context.getBeansOfType(BearerTokenAuthenticationFilter.class)).isEmpty();
        assertThat(context.getBean("loginFilterChain", SecurityFilterChain.class).getFilters())
                .noneMatch(BearerTokenAuthenticationFilter.class::isInstance);
        assertThat(context.getBean("bearerTokenFilterChain", SecurityFilterChain.class).getFilters())
                .filteredOn(BearerTokenAuthenticationFilter.class::isInstance).hasSize(1);
    }

    @Test
    void passwordAuthenticationErasesCredentialsWithoutReadingSessions(@Autowired AuthenticationManager manager) {
        sysUser.setSysUserPwd(passwordEncoder.encode("fixture-password"));
        when(sysUserService.getBySysUserCode("account")).thenReturn(Optional.of(sysUser));

        var invalid = UsernamePasswordAuthenticationToken.unauthenticated("account", "wrong-password");
        assertThatThrownBy(() -> manager.authenticate(invalid)).isInstanceOf(BadCredentialsException.class);
        var result = manager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("account", "fixture-password"));
        var loginUser = (LoginUserDetails) result.getPrincipal();
        assertThat(result.getCredentials()).isNull();
        assertThat(loginUser.getPassword()).isNull();
        assertThat(loginUser.isSessionPrincipal()).isFalse();
        verify(passwordEncoder).matches("fixture-password", sysUser.getSysUserPwd());
        verifyNoInteractions(loginCredentialStore);
    }

    @Test
    void rejectsNonPostRequestsToLoginEndpoints() throws Exception {
        for (String path : List.of("/system/login/sign-in", "/system/login/sign-out")) {
            mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, "Bearer stale"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
        }
        verifyNoInteractions(loginCredentialStore, sysUserService);
    }

    @Test
    void selfServiceUsesBearerIdentityWithoutFileOrUserManagementPermissions() throws Exception {
        for (var request : List.of(get("/system/profile/detail"), get("/system/profile/avatar"),
                get("/rights/sys-user/avatar").param("sysUserId", "other"),
                post("/system/profile/update"), post("/system/profile/change-pwd"),
                post("/system/profile/upload-avatar"), post("/system/profile/reset-avatar"))) {
            mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
        }
        verifyNoInteractions(sysUserService, sysFileFacade);
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        sysUser.setAvatarFileId("mine");
        sysUser.setSysUserPwd("secret");
        when(sysUserService.getOptById("user")).thenReturn(Optional.of(sysUser));
        when(sysUserService.getAvatarFileIdById("user")).thenReturn(Optional.of("mine"));
        mvc.perform(get("/system/profile/detail").param("sysUserId", "other")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.sysUserName").value("Fixture"))
                .andExpect(jsonPath("$.data.avatarFileId").value("mine"))
                .andExpect(jsonPath("$.data.sysUserPwd").doesNotExist());
        mvc.perform(get("/system/profile/avatar").param("sysFileId", "other")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk());
        mvc.perform(get("/rights/sys-user/avatar").param("sysUserId", "other")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk());
        verify(sysFileFacade).doGetAvatar(eq("other"), eq(false), any());
        verify(sysFileFacade).doGetAvatar(eq("user"), eq(false), any());
        verify(sysFileFacade, never()).doPreview(eq("other"), any());
        verify(sysUserService, never()).getOptById("other");
    }

    @Test
    void protectsNewBusinessWritesWithHeaderBearerOnly() throws Exception {
        String path = "/inventory/stock";
        var session = new MockHttpSession();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated("user", null, List.of()));
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        for (var request : List.of(post(path), post(path).session(session), post(path).cookie(new Cookie("access_token", "valid")),
                post(path).header(HttpHeaders.AUTHORIZATION, "Basic dXNlcjpwYXNz"), post(path).param("access_token", "valid"))) {
            mvc.perform(request).andExpect(status().isOk())
                    .andExpect(header().doesNotExist(HttpHeaders.WWW_AUTHENTICATE))
                    .andExpect(jsonPath("$.code").value(4001));
        }
        verifyNoInteractions(loginCredentialStore);
        var result = mvc.perform(post(path).header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(content().string("user")).andReturn();
        assertThat(result.getRequest().getSession(false)).isNull();
        verify(loginCredentialStore).getSession("valid");
        verifyNoInteractions(sysUserService);
        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Nested
    @SpringJUnitWebConfig(StaticResourceSecurityConfiguration.class)
    class EmbeddedFrontend {

        @Test
        void onlyPublicPageAndAssetReadsUseTheStaticChain(@Autowired WebApplicationContext context,
                                                         @Autowired List<SecurityFilterChain> chains) throws Exception {
            var resources = context.getBean("staticResourceFilterChain", SecurityFilterChain.class);
            assertThat(chains).containsExactly(context.getBean("loginFilterChain", SecurityFilterChain.class),
                    resources, context.getBean("bearerTokenFilterChain", SecurityFilterChain.class));
            for (String path : List.of("/", "/index.html", "/favicon.ico", "/_app-config-5.8.0-hash.js",
                    "/assets/js/entry-main-hash.js", "/assets/css/main-hash.css", "/assets/woff/font-hash.woff")) {
                assertThat(resources.matches(get(path).buildRequest(context.getServletContext()))).isTrue();
                assertThat(resources.matches(head(path).buildRequest(context.getServletContext()))).isTrue();
                mvc.perform(post(path)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
            }
            for (String path : List.of("/system/login/context", "/rights/sys-user/page", "/basedata/sys-dict/page",
                    "/assets-private/info", "/internal.js", "/_app-config-private.json")) {
                mvc.perform(get(path)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
            }
            verifyNoInteractions(loginCredentialStore, sysUserService);
        }
    }

    @Nested
    @SpringJUnitWebConfig(PartnerConfiguration.class)
    class WebsiteSecurity {

        @Test
        void adminUsesItsOwnManagerWhenWebsiteHasAPrimaryManager(
                @Autowired AuthenticationManager partnerAuthenticationManager) throws Exception {
            mockSingleIdentityLogin();
            when(loginCredentialStore.getSession("valid"))
                    .thenReturn(Optional.of(new LoginSession("user", "rights")));
            when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));

            mvc.perform(post("/system/login/sign-in").contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"sysUserCode":"account","sysUserPwd":"fixture-password"}
                                    """))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                    .andExpect(jsonPath("$.data.accessToken").value("valid"));
            mvc.perform(post("/inventory/stock").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                    .andExpect(status().isOk()).andExpect(content().string("user"));
            verifyNoInteractions(partnerAuthenticationManager);
        }

        @Test
        void insertsSpecificChainBetweenLoginAndBearerToken(@Autowired List<SecurityFilterChain> chains,
                                                         @Autowired WebApplicationContext context) throws Exception {
            assertThat(chains).containsExactly(context.getBean("loginFilterChain", SecurityFilterChain.class),
                    context.getBean("partnerFilterChain", SecurityFilterChain.class),
                    context.getBean("bearerTokenFilterChain", SecurityFilterChain.class));
            mvc.perform(get("/partner/status").header(HttpHeaders.AUTHORIZATION, "Bearer stale"))
                    .andExpect(status().isOk()).andExpect(content().string("ready"));
            mvc.perform(post("/partner/status")).andExpect(status().isForbidden());
            String expiredToken = "a".repeat(64) + "." + "b".repeat(43);
            when(loginCredentialStore.revokeSession(expiredToken)).thenReturn(new SessionRevocation(true, null));
            mvc.perform(post("/system/login/sign-out").header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
            mvc.perform(post("/inventory/stock")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(4001));
            mvc.perform(get(DETAIL)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
            verify(loginCredentialStore, never()).getSession(anyString());
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class PartnerConfiguration {

        @Bean
        @Primary
        AuthenticationManager partnerAuthenticationManager() {
            return mock(AuthenticationManager.class);
        }

        @Bean
        @Order(2)
        SecurityFilterChain partnerFilterChain(HttpSecurity http) {
            return http.securityMatcher("/partner/status")
                    .authorizeHttpRequests(auth -> auth.anyRequest().permitAll()).build();
        }
    }

    @Nested
    @SpringJUnitWebConfig(ReplacementConfiguration.class)
    @TestPropertySource(properties = "spring.autoconfigure.exclude=com.joeableframework.admin.common.config.AdminSecurityAutoConfiguration")
    @MockitoBean(name = "loginAuthenticationManager", types = AuthenticationManager.class)
    class WebsiteReplacement {

        @Test
        void explicitlyReplacesAdminSecurity(@Autowired WebApplicationContext context) throws Exception {
            assertThat(context.getBeansOfType(AuthenticationManager.class)).containsOnlyKeys("loginAuthenticationManager");
            assertThat(context.getBeansOfType(SecurityFilterChain.class)).containsOnlyKeys("websiteFilterChain");
            mvc.perform(get(DETAIL)).andExpect(status().isForbidden());
            verifyNoInteractions(loginCredentialStore, sysUserService);
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class ReplacementConfiguration {

        @Bean
        SecurityFilterChain websiteFilterChain(HttpSecurity http) {
            return http.authorizeHttpRequests(auth -> auth.anyRequest().denyAll()).build();
        }
    }

    private void mockSingleIdentityLogin() {
        sysUser.setSysUserPwd(passwordEncoder.encode("fixture-password"));
        when(sysUserService.getBySysUserCode("account")).thenReturn(Optional.of(sysUser));
        when(sysUserService.clearPasswordFailures(sysUser)).thenReturn(true);
        when(sysUserService.updateLastLoginById(eq(sysUser), any(LocalDateTime.class), anyString())).thenReturn(true);
        when(sysRightsMapper.listBySysUserId("user")).thenReturn(List.of(identity));
        when(loginCredentialStore.issueSession("user", "rights")).thenReturn("valid");
    }

    @Test
    void signsInWithoutReusingBearerAndSignsOutIdempotently() throws Exception {
        mockSingleIdentityLogin();
        mvc.perform(post("/system/login/sign-in").header(HttpHeaders.AUTHORIZATION, "Bearer stale")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sysUserCode":"account","sysUserPwd":"fixture-password"}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.accessToken").value("valid"))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
        verify(loginCredentialStore, never()).getSession("stale");
        mvc.perform(get(DETAIL)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
        when(loginCredentialStore.revokeSession("valid")).thenReturn(new SessionRevocation(true, null));
        var logout = post("/system/login/sign-out").header(HttpHeaders.AUTHORIZATION, "Bearer valid");
        mvc.perform(logout).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        mvc.perform(logout).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        verify(loginCredentialStore, never()).getSession("valid");
        mvc.perform(post("/system/login/sign-out").header(HttpHeaders.AUTHORIZATION, "Bearer bad token"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
    }

    @Test
    void ordinaryUsersCanReadOptionsButCannotManageDictionaries() throws Exception {
        String options = "/basedata/sys-dict/options";
        String body = """
                {"dictCodes":["DATA_SCOPE"]}
                """;
        mvc.perform(post(options).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        for (var request : List.of(get("/basedata/sys-dict/page").param("page", "1").param("pageSize", "10"),
                post("/basedata/sys-dict/sync"),
                get("/basedata/sys-dict-item/list").param("sysDictId", "dict"))) {
            mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4003));
        }
        verifyNoInteractions(sysDictFacade);
        when(sysDictFacade.doListOptions(any())).thenReturn(R.ok(Map.of("DATA_SCOPE", List.of())));
        mvc.perform(post(options).header(HttpHeaders.AUTHORIZATION, "Bearer valid")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.DATA_SCOPE").isArray());
        identity.setSysRoleCode("001");
        when(sysDictFacade.doSync()).thenReturn(R.ok(null));
        mvc.perform(post("/basedata/sys-dict/sync").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
    }

    @Test
    void dictionaryPageBindsKeywordWithExistingFiltersAndRejectsOverlongSearches() throws Exception {
        String page = "/basedata/sys-dict/page";
        identity.setSysRoleCode("001");
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        when(sysDictFacade.doPageGrid(any())).thenReturn(R.ok(new PageResult<>(List.of(), 0)));

        mvc.perform(get(page).header(HttpHeaders.AUTHORIZATION, "Bearer valid")
                        .param("page", "2").param("pageSize", "10").param("keyword", "data_%")
                        .param("sysDictCode", "DATA").param("sysDictName", "范围")
                        .param("enabled", "true").param("fixed", "false"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.items").isArray()).andExpect(jsonPath("$.data.total").value(0));
        mvc.perform(get(page).header(HttpHeaders.AUTHORIZATION, "Bearer valid")
                        .param("page", "1").param("pageSize", "10").param("keyword", "a".repeat(101)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.data.errors[0].field").value("keyword"));

        var query = ArgumentCaptor.forClass(SysDictPageQuery.class);
        verify(sysDictFacade).doPageGrid(query.capture());
        assertThat(query.getValue().getKeyword()).isEqualTo("data_%");
        assertThat(query.getValue().getSysDictCode()).isEqualTo("DATA");
        assertThat(query.getValue().getSysDictName()).isEqualTo("范围");
        assertThat(query.getValue().getEnabled()).isTrue();
        assertThat(query.getValue().getFixed()).isFalse();
    }

    @Test
    void loadsTreeOptionsFromRegisteredRootsAndChecksAccess() throws Exception {
        String options = "/rights/sys-role-auth/tree-options";
        mvc.perform(get(options)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        mvc.perform(get(options).header(HttpHeaders.AUTHORIZATION, "Bearer valid")).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4003));
        when(sysResMapper.listPermissionsBySysRoleId("role", false, ROOT_IDS))
                .thenReturn(Set.of("Admin:Rights:SysRoleAuth:Tree"));
        mvc.perform(get(options).header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.length()").value(SysResTreeEnum.values().length))
                .andExpect(jsonPath("$.data[0].code").value("SYS_RES_WEB_TREE"))
                .andExpect(jsonPath("$.data[0].website").value(true))
                .andExpect(jsonPath("$.data[1].code").value("SYS_RES_PDA_TREE"))
                .andExpect(jsonPath("$.data[1].label").value("手持终端"));
        identity.setSysRoleCode("001");
        mvc.perform(get(options).header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        for (SysResTreeEnum tree : SysResTreeEnum.values()) {
            mvc.perform(get("/rights/sys-res/tree").param("treeCode", tree.getCode())
                            .header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                    .andExpect(jsonPath("$.data.rootId").value(tree.getId()));
        }
        for (String code : List.of("unknown", "sys_res_web_tree", "SYS_RES_WEB_ROOT", " SYS_RES_WEB_TREE ")) {
            mvc.perform(get("/rights/sys-res/tree").param("treeCode", code)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                    .andExpect(jsonPath("$.data.errors[0].field").value("treeCode"));
        }
    }

    @Test
    void contextUsesOnlyTheAuthenticatedIdentityAndPrunesEmptyFolders() throws Exception {
        String root = SysResTreeEnum.SYS_RES_WEB_TREE.getId();
        var folder = menu("folder", root, SysResTypeEnum.FOLDER);
        var page = menu("page", "folder", SysResTypeEnum.MENU);
        page.setRouteName("Inventory");
        page.setRoutePath("/inventory");
        page.setComponent("/inventory/index");
        page.setRouteMeta("{\"icon\":\"lucide:house\"}");
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        when(sysResMapper.listPermissionsBySysRoleId(eq("role"), eq(false), eq(ROOT_IDS)))
                .thenReturn(Set.of(PERMISSION));
        when(sysRoleAuthMapper.<String>selectObjs(any())).thenReturn(List.of("PAGE", "other", "button", "orphan"));
        when(sysResMapper.selectList(any()))
                .thenReturn(List.of(page, menu("empty", root, SysResTypeEnum.FOLDER), folder,
                        menu("hidden", "empty", SysResTypeEnum.MENU), menu("other", root, SysResTypeEnum.MENU),
                        menu("orphan", "disabled", SysResTypeEnum.MENU)));

        when(sysUserService.getAvatarFileIdById("user")).thenReturn(Optional.of("my-avatar"));
        mvc.perform(get("/system/login/context").param("sysRoleId", "other").param("sysUserId", "other")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.currentRights.sysRightsId").value("rights"))
                .andExpect(jsonPath("$.data.currentRights.sysUserId").value("user"))
                .andExpect(jsonPath("$.data.currentRights.sysUserCode").value("account"))
                .andExpect(jsonPath("$.data.currentRights.sysUserName").value("Fixture"))
                .andExpect(jsonPath("$.data.currentRights.sysRoleId").value("role"))
                .andExpect(jsonPath("$.data.currentRights.sysRoleCode").value("001001"))
                .andExpect(jsonPath("$.data.currentRights.sysRoleName").value("Staff"))
                .andExpect(jsonPath("$.data.currentRights.sysOrgId").value("org"))
                .andExpect(jsonPath("$.data.currentRights.sysOrgCode").value("001"))
                .andExpect(jsonPath("$.data.currentRights.sysOrgName").value("Org"))
                .andExpect(jsonPath("$.data.currentRights.length()").value(10))
                .andExpect(jsonPath("$.data.length()").value(4))
                .andExpect(jsonPath("$.data.avatarFileId").value("my-avatar"))
                .andExpect(jsonPath("$.data.permissions[0]").value(PERMISSION))
                .andExpect(jsonPath("$.data.menus.length()").value(2))
                .andExpect(jsonPath("$.data.menus[0].children[0].routeMeta.icon").value("lucide:house"))
                .andExpect(jsonPath("$.data.menus[0].children[0].parentId").doesNotExist())
                .andExpect(jsonPath("$.data.menus[1].sysResId").value("other"));
        verify(loginCredentialStore).getSession("valid");
        verify(sysRightsMapper).getBySysUserIdAndSysRightsId("user", "rights");
        verify(sysResMapper).listPermissionsBySysRoleId(eq("role"), eq(false), eq(ROOT_IDS));
        verify(sysUserService).getAvatarFileIdById("user");
        verify(sysUserService, never()).getAvatarFileIdById("other");
    }

    @Test
    void contextSupportsAdministratorAndEmptyNavigation() throws Exception {
        identity.setSysRoleCode("001");
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        mvc.perform(get("/system/login/context").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.menus").isEmpty())
                .andExpect(jsonPath("$.data.permissions").isEmpty());
        verify(sysResMapper).selectList(any());
        verify(sysRoleAuthMapper, never()).selectObjs(any());
    }

    @Test
    void contextWithoutGrantsSkipsTheMenuQueryAndButtonsAloneDoNotGrantTheirPage() throws Exception {
        String root = SysResTreeEnum.SYS_RES_WEB_TREE.getId();
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        when(sysRoleAuthMapper.<String>selectObjs(any())).thenReturn(List.of()).thenReturn(List.of("button"));
        when(sysResMapper.selectList(any())).thenReturn(List.of(menu("page", root, SysResTypeEnum.MENU)));
        mvc.perform(get("/system/login/context").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.menus").isEmpty());
        verify(sysResMapper, never()).selectList(any());
        mvc.perform(get("/system/login/context").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.menus").isEmpty());
        verify(sysResMapper).selectList(any());
    }

    private static SysRes menu(String id, String parentId, SysResTypeEnum type) {
        SysRes menu = new SysRes();
        menu.setSysResId(id);
        menu.setParentId(parentId);
        menu.setSysResType(type);
        return menu;
    }

    @Test
    void rejectsMissingMalformedAndUnconfirmedCredentialsWithoutAChallenge() throws Exception {
        for (var request : List.of(get(DETAIL), get(DETAIL).param("access_token", "query"),
                get("/system/login/context"), get("/system/login/context").header(HttpHeaders.AUTHORIZATION, "Bearer pending"),
                get(DETAIL).header(HttpHeaders.AUTHORIZATION, "Basic fixture"),
                get(DETAIL).header(HttpHeaders.AUTHORIZATION, "Bearer invalid syntax"),
                get(DETAIL).header(HttpHeaders.AUTHORIZATION, "Bearer ticket"),
                post("/rights/sys-user/delete-by-id").param("sysUserId", "user"), get("/unlisted"))) {
            mvc.perform(request).andExpect(status().isOk())
                    .andExpect(header().doesNotExist(HttpHeaders.WWW_AUTHENTICATE))
                    .andExpect(jsonPath("$.code").value(4001));
        }
        verify(loginCredentialStore).getSession("ticket");
        verify(loginCredentialStore, never()).getSession("query");
        verifyNoInteractions(sysUserService, sysRightsMapper);
        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void reloadsCurrentRightsAndOrgCodesAndExposesOnlyTheSessionPrincipal(
            @Autowired LoginUserIdProvider audit) throws Exception {
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        when(sysResMapper.listPermissionsBySysRoleId(eq("role"), eq(false), eq(ROOT_IDS)))
                .thenReturn(Set.of(PERMISSION)).thenReturn(Set.of(PERMISSION)).thenReturn(Set.of(PERMISSION)).thenReturn(Set.of());
        when(sysRightsExtraMapper.<String>selectObjs(any()))
                .thenReturn(List.of("001002")).thenReturn(List.of("001003")).thenReturn(List.of());
        var observed = new ArrayList<Set<String>>();
        identity.setDataScopeCode("3");
        when(sysUserService.getManagementDetail("user", false)).thenAnswer(invocation -> {
            var principal = SecurityUtil.requireLoginUser();
            assertThat(principal.getDataScopeCode()).isEqualTo("3");
            assertThat(principal.getSysRightsId()).isEqualTo("rights");
            assertThat(principal.getSysOrgCode()).isEqualTo("001");
            assertThat(principal.getPassword()).isNull();
            assertThat(SecurityContextHolder.getContext().getAuthentication().getCredentials()).isNull();
            assertThat(audit.getLoginUserId()).contains("user");
            observed.add(principal.getSysOrgCodes());
            return Optional.of(sysUser);
        });

        var request = get(DETAIL).header(HttpHeaders.AUTHORIZATION, "Bearer valid");
        var result = mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.sysUserId").value("user")).andReturn();
        assertThat(result.getRequest().getSession(false)).isNull();
        assertThat(audit.getLoginUserId()).isEmpty();
        mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4003));
        assertThat(observed).containsExactly(Set.of("001002"), Set.of("001003"), Set.of());
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.empty());
        mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
    }

    @Test
    void asynchronouslyRecordsSuccessfulAndFailedFileOperations(@Autowired WebApplicationContext context) throws Exception {
        // 复用的上下文可能仍有上一个用例的异步写入，先等操作日志队列排空。
        context.getBean("joeableSysLogExecutor", ThreadPoolTaskExecutor.class)
                .submit(() -> {}).get(5, TimeUnit.SECONDS);
        clearInvocations(sysLogMapper);
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        when(sysResMapper.listPermissionsBySysRoleId(eq("role"), eq(false), eq(ROOT_IDS)))
                .thenReturn(Set.of("Admin:BaseData:SysFile:DeleteById"));
        when(sysFileFacade.doDeleteById("file")).thenReturn(R.ok(), R.fail(ResultCode.RESOURCE_NOT_FOUND));
        for (int code : new int[]{0, 4004}) {
            mvc.perform(post("/basedata/sys-file/delete-by-id").param("sysFileId", "file")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                    .andExpect(jsonPath("$.code").value(code));
        }
        var logs = ArgumentCaptor.forClass(SysLog.class);
        verify(sysLogMapper, timeout(5000).times(2)).insert(logs.capture());
        assertThat(logs.getAllValues()).extracting(SysLog::getResultCode).containsExactly(0, 4004);
        assertThat(logs.getAllValues()).extracting(SysLog::getSuccess).containsExactly(true, false);
        assertThat(logs.getAllValues()).extracting(SysLog::getTraceId).doesNotHaveDuplicates();
        assertThat(logs.getAllValues()).allSatisfy(log -> {
            assertThat(log.getOperatorId()).isEqualTo("user");
            assertThat(log.getRoutePattern()).isEqualTo("/basedata/sys-file/delete-by-id");
            assertThat(log.getTraceId()).matches("[0-9a-f]{32}");
        });
    }

    @Test
    void operationLogPageAndDetailsUseIndependentPermissions() throws Exception {
        String page = "/logging/sys-log/page?page=1&pageSize=10";
        String detail = "/logging/sys-log/get-by-id?sysLogId=log";
        mvc.perform(get(page)).andExpect(jsonPath("$.code").value(4001));
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        var row = new SysLogRow();
        row.setOperatorCode("user");
        row.setOperatorName("姓名");
        var log = new SysLogDetail();
        log.setOperatorId("deleted");
        when(sysLogFacade.doPageGrid(any())).thenReturn(new PageResult<>(List.of(row), 1));
        when(sysLogFacade.doGetById("log")).thenReturn(log);
        mvc.perform(get(page).header(HttpHeaders.AUTHORIZATION, "Bearer valid")).andExpect(jsonPath("$.code").value(4003));
        when(sysResMapper.listPermissionsBySysRoleId(eq("role"), eq(false), eq(ROOT_IDS)))
                .thenReturn(Set.of("Admin:Logging:SysLog:Page"));
        mvc.perform(get(page).header(HttpHeaders.AUTHORIZATION, "Bearer valid")).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.items[0].operatorCode").value("user"))
                .andExpect(jsonPath("$.data.items[0].operatorName").value("姓名"));
        mvc.perform(get(detail).header(HttpHeaders.AUTHORIZATION, "Bearer valid")).andExpect(jsonPath("$.code").value(4003));
        when(sysResMapper.listPermissionsBySysRoleId(eq("role"), eq(false), eq(ROOT_IDS)))
                .thenReturn(Set.of("Admin:Logging:SysLog:GetById"));
        mvc.perform(get(detail).header(HttpHeaders.AUTHORIZATION, "Bearer valid")).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.operatorId").value("deleted"))
                .andExpect(jsonPath("$.data.operatorName").doesNotExist());
    }

    @Test
    void loginLogPageAndDetailsUseIndependentPermissions() throws Exception {
        String page = "/logging/sys-login-log/page?page=1&pageSize=10";
        String detail = "/logging/sys-login-log/get-by-id?sysLoginLogId=log";
        mvc.perform(get(page)).andExpect(jsonPath("$.code").value(4001));
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        when(sysLoginLogFacade.doPageGrid(any())).thenReturn(new PageResult<>(List.of(), 0));
        when(sysLoginLogFacade.doGetById("log")).thenReturn(new SysLoginLogDetail());
        mvc.perform(get(page).header(HttpHeaders.AUTHORIZATION, "Bearer valid")).andExpect(jsonPath("$.code").value(4003));
        when(sysResMapper.listPermissionsBySysRoleId(eq("role"), eq(false), eq(ROOT_IDS)))
                .thenReturn(Set.of("Admin:Logging:SysLoginLog:Page"));
        mvc.perform(get(page).header(HttpHeaders.AUTHORIZATION, "Bearer valid")).andExpect(jsonPath("$.code").value(0));
        mvc.perform(get(page).param("eventType", "INVALID").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(jsonPath("$.code").value(4000));
        mvc.perform(get(page).param("startTime", "2026-01-02 00:00:00").param("endTime", "2026-01-01 00:00:00")
                .header(HttpHeaders.AUTHORIZATION, "Bearer valid")).andExpect(jsonPath("$.code").value(4000));
        mvc.perform(get(detail).header(HttpHeaders.AUTHORIZATION, "Bearer valid")).andExpect(jsonPath("$.code").value(4003));
        when(sysResMapper.listPermissionsBySysRoleId(eq("role"), eq(false), eq(ROOT_IDS)))
                .thenReturn(Set.of("Admin:Logging:SysLoginLog:GetById"));
        mvc.perform(get(detail).header(HttpHeaders.AUTHORIZATION, "Bearer valid")).andExpect(jsonPath("$.code").value(0));
    }

    @Test
    void authenticatedUploadNeedsNoFileMenuAndNeverExposesStorageLocations() throws Exception {
        String path = "/basedata/sys-file/upload";
        mvc.perform(multipart(path).file("file", new byte[]{42})).andExpect(jsonPath("$.code").value(4001));
        verifyNoInteractions(sysFileFacade);
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        var result = new SysFileUploadResult();
        result.setSysFileId("new");
        result.setHasThumbnail(true);
        when(sysFileFacade.doUpload(any())).thenReturn(result);
        mvc.perform(multipart(path).file("file", new byte[]{42}).header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.sysFileId").value("new"))
                .andExpect(jsonPath("$.data.hasThumbnail").value(true))
                .andExpect(jsonPath("$.data.filePath").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.fileUrl").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.platform").doesNotHaveJsonPath());
        verify(sysFileFacade).doUpload(any());
    }

    @Test
    void filePageDoesNotGrantAccessToContentOrDeletion() throws Exception {
        String base = "/basedata/sys-file";
        mvc.perform(get(base + "/page?page=1&pageSize=10")).andExpect(jsonPath("$.code").value(4001));
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        when(sysResMapper.listPermissionsBySysRoleId(eq("role"), eq(false), eq(ROOT_IDS)))
                .thenReturn(Set.of("Admin:BaseData:SysFile:Page"));
        var row = new SysFileRow();
        row.setUploaderName("上传人");
        when(sysFileFacade.doPageGrid(any())).thenReturn(new PageResult<>(List.of(row), 1));
        mvc.perform(get(base + "/page?page=1&pageSize=10").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.items[0].uploaderName").value("上传人"))
                .andExpect(jsonPath("$.data.items[0].createId").doesNotHaveJsonPath());
        for (var request : List.of(get(base + "/preview"), get(base + "/thumbnail"), get(base + "/download"), post(base + "/delete-by-id"))) {
            mvc.perform(request.param("sysFileId", "file").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4003));
        }
    }

    @Test
    void aWebPlannerCanPreviewSelectedLinesWithoutReceivingWriteOrHandheldPermissions() throws Exception {
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        when(sysResMapper.listPermissionsBySysRoleId(eq("role"), eq(false), eq(ROOT_IDS)))
                .thenReturn(Set.of("Ecwms:Locout:JobTask:PlanPreview", "Ecwms:Locout:JobPick:Page"));
        when(locoutTaskFacade.doPlanPreview(any())).thenReturn(List.of());
        String selection = """
                {"items":[{"locoutJobTaskItemId":"task","version":1}]}
                """;
        mvc.perform(post("/locout/job-task/plan-preview").header(HttpHeaders.AUTHORIZATION, "Bearer valid")
                        .contentType(MediaType.APPLICATION_JSON).content(selection))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        verify(locoutTaskFacade).doPlanPreview(any());
        String allocation = """
                {"eventKey":"selection","items":[{"locoutJobTaskItemId":"task","version":1}]}
                """;
        for (var request : List.of(post("/locout/job-task/plan").content(allocation),
                post("/locout/job-task/cancel-plan").content(allocation),
                get("/pda/pick/scan?warehouseId=wh&number=job&wave=false"),
                post("/pda/load/confirm").content("""
                        {"warehouseId":"wh","eventKey":"load","selectionMode":"JOB","items":[{"id":"job","version":1}]}
                        """))) {
            mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer valid").contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4003));
        }
        verify(locoutTaskFacade, never()).doPlan(any());
        verify(locoutTaskFacade, never()).doCancelPlan(any());
    }

    @Test
    void costPreviewDoesNotGrantGenerationOrAccessToBillsAndTheirPriceSnapshots() throws Exception {
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        when(sysResMapper.listPermissionsBySysRoleId(eq("role"), eq(false), eq(ROOT_IDS)))
                .thenReturn(Set.of("Ecwms:Cost:Calculate:Preview"));
        when(calculateFacade.doPreview(any())).thenReturn(List.of());
        String preview = """
                {"warehouseId":"wh","date":"2026-12-17","costContractIds":["contract"]}
                """;
        mvc.perform(post("/cost/calculate/preview").header(HttpHeaders.AUTHORIZATION, "Bearer valid")
                        .contentType(MediaType.APPLICATION_JSON).content(preview))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        verify(calculateFacade).doPreview(any());

        String generation = """
                {"warehouseId":"wh","contracts":[{"costContractId":"contract","date":"2026-12-17",
                  "eventKey":"generate","fingerprint":"quote"}]}
                """;
        for (var request : List.of(post("/cost/calculate/generate").content(generation),
                get("/cost/bill/get-by-id?costId=bill"),
                get("/cost/bill/trace?costItemId=item"),
                get("/cost/rate/get-by-id?costRateId=rate"))) {
            mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer valid").contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4003));
        }
        verify(calculateFacade, never()).doGenerate(any());
    }

    @Test
    void pagePermissionDoesNotGrantDetailsOrWrites() throws Exception {
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        when(sysResMapper.listPermissionsBySysRoleId(eq("role"), eq(false), eq(ROOT_IDS)))
                .thenReturn(Set.of("Admin:Rights:SysUser:Page"));
        when(sysUserService.listPage(any())).thenReturn(new PageResult<>(List.of(sysUser), 1));
        mvc.perform(get("/rights/sys-user/page?page=1&pageSize=10").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.total").value(1));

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
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4003));
        }
        verify(sysUserService, never()).getOptById(anyString());
        verify(loginCredentialStore, never()).revokeAllByUserId(anyString());
    }

    @Test
    void protectsAllResourceEndpointsByCurrentRoleEvenWithPermissionCodes() throws Exception {
        String base = "/rights/sys-res";
        String folder = """
                {"treeCode":"SYS_RES_WEB_TREE","parentId":"root","sysResType":"FOLDER","sysResName":"库存"}
                """;
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        when(sysResMapper.listPermissionsBySysRoleId(eq("role"), eq(false), eq(ROOT_IDS)))
                .thenReturn(Set.of("Admin:Rights:SysRes:Tree", "Admin:Rights:SysRes:Create"));
        String json = """
                {"treeCode":"SYS_RES_WEB_TREE","children":[{"sysResName":"仓库","sysResType":"FOLDER","routeName":"Stock"}]}
                """;
        for (var request : List.of(get(base + "/tree?treeCode=SYS_RES_WEB_TREE"),
                post(base + "/import").content(json),
                get(base + "/get-by-id?sysResId=id"), post(base + "/create").content(folder),
                post(base + "/update-by-id").content("""
                        {"treeCode":"SYS_RES_PDA_TREE","parentId":"root","sysResType":"FOLDER","sysResName":"库存",
                         "sysResId":"id","sortNo":0,"enabled":false}
                        """),
                post(base + "/enabled").content("""
                        {"sysResId":"id","enabled":false}
                        """),
                post(base + "/delete-by-id?sysResId=id"))) {
            mvc.perform(request.contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
            mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4003));
        }
        verify(sysResMapper, never()).selectList(any());
        identity.setSysRoleCode("001");
        mvc.perform(get(base + "/tree?treeCode=SYS_RES_WEB_TREE").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.children").isEmpty())
                .andExpect(jsonPath("$.data.rootId").value(SysResTreeEnum.SYS_RES_WEB_TREE.getId()));
        mvc.perform(get(base + "/tree?treeCode=unknown").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000));
        mvc.perform(post(base + "/create").header(HttpHeaders.AUTHORIZATION, "Bearer valid")
                        .contentType(MediaType.APPLICATION_JSON).content(folder))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4004));
        mvc.perform(post(base + "/create").header(HttpHeaders.AUTHORIZATION, "Bearer valid")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"treeCode":"SYS_RES_WEB_TREE","parentId":"root","sysResType":"MENU","sysResName":"库存",
                                 "routeName":"Stock","routePath":"/stock"}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.data.errors[0].field").value("component"));
    }

    @Test
    void preservesCollectionIndicesAndNestedFieldsInValidationErrors() throws Exception {
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        identity.setSysRoleCode("001");
        mvc.perform(post("/rights/sys-rights/create").header(HttpHeaders.AUTHORIZATION, "Bearer valid")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"sysUserId":"user","sysOrgId":"org","sysRoleId":"role","dataScope":"1",
                                 "extraOrgIds":["valid"," ",null,"%s"]}
                                """.formatted("x".repeat(33))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.data.errors.length()").value(3))
                .andExpect(jsonPath("$.data.errors[0].field").value("extraOrgIds[1]"))
                .andExpect(jsonPath("$.data.errors[1].field").value("extraOrgIds[2]"))
                .andExpect(jsonPath("$.data.errors[2].field").value("extraOrgIds[3]"));
        var response = mvc.perform(post("/rights/sys-res/create").header(HttpHeaders.AUTHORIZATION, "Bearer valid")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"treeCode":"SYS_RES_WEB_TREE","parentId":"root","sysResName":"库存","sysResType":"MENU",
                                 "routeMeta":{"icon":"%s"},"permission":"invalid-permission"}
                                """.formatted("x".repeat(101))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                .andExpect(jsonPath("$.data.errors[0].field").value("permission"))
                .andExpect(jsonPath("$.data.errors[0].message").value("权限码必须采用四段式大驼峰格式"))
                .andExpect(jsonPath("$.data.errors[1].field").value("routeMeta.icon"))
                .andReturn().getResponse();
        assertThat(response.getContentAsString()).doesNotContain("invalid-permission", "[A-Z]");
    }

    @Test
    void reportsJsonBindingFailuresByFieldWithoutExposingRawValues() throws Exception {
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        identity.setSysRoleCode("001");
        for (String field : List.of("enabled", "dataScope")) {
            String value = field.equals("enabled") ? "null" : "\"invalid-scope\"";
            var response = mvc.perform(post("/rights/sys-rights/create").header(HttpHeaders.AUTHORIZATION, "Bearer valid")
                            .contentType(MediaType.APPLICATION_JSON).content("""
                                    {"%s":%s}
                                    """.formatted(field, value)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                    .andExpect(jsonPath("$.data.errors[0].field").value(field))
                    .andReturn().getResponse();
            assertThat(response.getContentAsString()).doesNotContain("invalid-scope", "Exception", "DataScopeEnum");
        }
    }

    @Test
    void creationRequiresAParentAndRoleCodesAreServerAssigned() throws Exception {
        identity.setSysRoleCode("001");
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        for (String path : List.of("create", "update-by-id")) {
            String required = path.equals("create") ? "\"parentId\":\"role\"" : "\"sysRoleId\":\"id\",\"sortNo\":1";
            for (String code : List.of("null", "\"001\"", "\"001001\"")) {
                mvc.perform(post("/rights/sys-role/" + path).header(HttpHeaders.AUTHORIZATION, "Bearer valid")
                                .contentType(MediaType.APPLICATION_JSON).content("""
                                        {"sysRoleName":"example",%s,"sysRoleCode":%s}
                                        """.formatted(required, code)))
                        .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000));
            }
        }
        for (var request : List.of(post("/rights/sys-org/create").content("""
                        {"sysOrgName":"second root","sysOrgType":"C"}
                        """), post("/rights/sys-role/create").content("""
                        {"sysRoleName":"second root"}
                        """))) {
            mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer valid").contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4000))
                    .andExpect(jsonPath("$.data.errors[0].field").value("parentId"));
        }
        verifyNoInteractions(sysRoleMapper, sysOrgMapper);
    }

    @Test
    void managementOperationsRequireTheirOwnPermission() throws Exception {
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        for (var request : List.of(get("/rights/sys-org/tree"), get("/rights/sys-user/page?page=1&pageSize=10"),
                get("/rights/sys-role/tree"), get("/rights/sys-rights/list?sysUserId=id"),
                get("/rights/sys-role-auth/tree?sysRoleId=id&treeCode=SYS_RES_WEB_TREE"),
                post("/rights/sys-role-auth/save").content("""
                        {"sysRoleId":"id","treeCode":"SYS_RES_WEB_TREE","sysResIds":[]}
                        """),
                post("/rights/sys-org/create").content("""
                        {"parentId":"org","sysOrgName":"test","sysOrgType":"C"}
                        """),
                post("/rights/sys-rights/delete-by-id?sysRightsId=id"),
                post("/rights/sys-role/enabled").content("""
                        {"sysRoleId":"id","enabled":false}
                        """))) {
            mvc.perform(request.contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
            mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4003));
        }
    }

    @Test
    void allowsAdministratorWithoutAnExplicitGrant() throws Exception {
        identity.setSysRoleCode("001");
        when(sysUserService.getManagementDetail("user", true)).thenReturn(Optional.of(sysUser));
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        mvc.perform(get(DETAIL).header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        verify(sysResMapper).listPermissionsBySysRoleId(eq("role"), eq(true), eq(ROOT_IDS));
    }

    @Test
    void reportsCredentialStoreFailureBeforeMvcWithoutAChallenge() throws Exception {
        when(loginCredentialStore.getSession("valid")).thenThrow(new ServiceUnavailableException("offline"));
        mvc.perform(get(DETAIL).header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(5003))
                .andExpect(jsonPath("$.message").value("服务暂不可用"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(header().doesNotExist(HttpHeaders.WWW_AUTHENTICATE));
        verifyNoInteractions(sysUserService, sysRightsMapper);
    }
}
