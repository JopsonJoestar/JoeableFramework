package com.joeableframework.website.ecwms;

import com.alibaba.druid.spring.boot4.autoconfigure.DruidDataSourceAutoConfigure;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResMenu;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.basedata.facade.ISysDictFacade;
import com.joeableframework.admin.modules.basedata.mapper.SysDictItemMapper;
import com.joeableframework.admin.modules.basedata.mapper.SysDictMapper;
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
import com.joeableframework.admin.modules.system.session.LoginCredentialStore;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.exception.ServiceUnavailableException;
import com.joeableframework.core.security.LoginUserIdProvider;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import com.joeableframework.website.ecwms.config.StaticResourceSecurityConfiguration;
import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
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

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitWebConfig(LoginSecurityTest.TestConfiguration.class)
@MockitoBean(types = {SysDictMapper.class, SysDictItemMapper.class, SysUserMapper.class, LettuceConnectionFactory.class})
class LoginSecurityTest {

    private static final List<String> ROOT_IDS = Arrays.stream(SysResTreeEnum.values()).map(SysResTreeEnum::getId).toList();
    private static final String DETAIL = "/rights/sys-user/get-by-id?sysUserId=user";
    private static final String PERMISSION = "Admin:Rights:SysUser:GetById";

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = {DruidDataSourceAutoConfigure.class, DataSourceAutoConfiguration.class})
    @Import(WebsiteController.class)
    static class TestConfiguration {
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
    private ISysUserService sysUserService;
    @MockitoBean
    private ISysDictFacade sysDictFacade;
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

    @BeforeEach
    void setUp(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
        sysUser.setSysUserId("user");
        sysUser.setSysUserCode("account");
        sysUser.setSysUserName("Fixture");
        sysUser.setEnabled(true);
        identity.setSysUserId(sysUser.getSysUserId());
        identity.setSysUserCode(sysUser.getSysUserCode());
        identity.setSysUserName(sysUser.getSysUserName());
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
            when(loginCredentialStore.revokeSession(expiredToken)).thenReturn(true);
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
        when(sysUserService.updateLoginFailuresById(sysUser, 0, null, null)).thenReturn(true);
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
        when(loginCredentialStore.revokeSession("valid")).thenReturn(true);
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
        identity.setSysRoleCode("ADMINISTRATOR");
        when(sysDictFacade.doSync()).thenReturn(R.ok(null));
        mvc.perform(post("/basedata/sys-dict/sync").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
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
        identity.setSysRoleCode("ADMINISTRATOR");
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
        String root = SysResTreeEnum.SYS_RES_WEB_ROOT.getId();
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
        when(sysResMapper.listWebsiteMenusBySysRoleId("role", false, root))
                .thenReturn(List.of(page, menu("empty", root, SysResTypeEnum.FOLDER), folder, menu("other", root, SysResTypeEnum.MENU)));

        mvc.perform(get("/system/login/context").param("sysRoleId", "other").param("sysUserId", "other")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.currentRights.sysRightsId").value("rights"))
                .andExpect(jsonPath("$.data.currentRights.sysUserId").value("user"))
                .andExpect(jsonPath("$.data.currentRights.sysUserCode").value("account"))
                .andExpect(jsonPath("$.data.currentRights.sysUserName").value("Fixture"))
                .andExpect(jsonPath("$.data.currentRights.sysRoleId").value("role"))
                .andExpect(jsonPath("$.data.currentRights.sysRoleCode").value("STAFF"))
                .andExpect(jsonPath("$.data.currentRights.sysRoleName").value("Staff"))
                .andExpect(jsonPath("$.data.currentRights.sysOrgId").value("org"))
                .andExpect(jsonPath("$.data.currentRights.sysOrgCode").value("001"))
                .andExpect(jsonPath("$.data.currentRights.sysOrgName").value("Org"))
                .andExpect(jsonPath("$.data.currentRights.length()").value(10))
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data.permissions[0]").value(PERMISSION))
                .andExpect(jsonPath("$.data.menus.length()").value(2))
                .andExpect(jsonPath("$.data.menus[0].children[0].routeMeta.icon").value("lucide:house"))
                .andExpect(jsonPath("$.data.menus[0].children[0].parentId").doesNotExist())
                .andExpect(jsonPath("$.data.menus[1].sysResId").value("other"));
        verify(loginCredentialStore).getSession("valid");
        verify(sysRightsMapper).getBySysUserIdAndSysRightsId("user", "rights");
        verify(sysResMapper).listPermissionsBySysRoleId(eq("role"), eq(false), eq(ROOT_IDS));
        verifyNoInteractions(sysUserService);
    }

    @Test
    void contextSupportsAdministratorAndEmptyNavigation() throws Exception {
        identity.setSysRoleCode("ADMINISTRATOR");
        when(loginCredentialStore.getSession("valid")).thenReturn(Optional.of(new LoginSession("user", "rights")));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.of(identity));
        mvc.perform(get("/system/login/context").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.menus").isEmpty())
                .andExpect(jsonPath("$.data.permissions").isEmpty());
        verify(sysResMapper).listWebsiteMenusBySysRoleId("role", true, SysResTreeEnum.SYS_RES_WEB_ROOT.getId());
    }

    private static SysResMenu menu(String id, String parentId, SysResTypeEnum type) {
        SysResMenu menu = new SysResMenu();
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
                .thenReturn(Set.of(PERMISSION)).thenReturn(Set.of(PERMISSION)).thenReturn(Set.of());
        when(sysRightsExtraMapper.listOrgCodesBySysRightsId("rights")).thenReturn(Set.of("002")).thenReturn(Set.of("003"));
        var observed = new ArrayList<Set<String>>();
        when(sysUserService.getOptById("user")).thenAnswer(invocation -> {
            var principal = SecurityUtil.requireLoginUser();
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
        mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4003));
        assertThat(observed).containsExactly(Set.of("002"), Set.of("003"));
        when(sysRightsMapper.getBySysUserIdAndSysRightsId("user", "rights")).thenReturn(Optional.empty());
        mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(4001));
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
        verify(sysResMapper, never()).listByRootId(anyString());
        identity.setSysRoleCode("ADMINISTRATOR");
        mvc.perform(get(base + "/tree?treeCode=SYS_RES_WEB_TREE").header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.children").isEmpty())
                .andExpect(jsonPath("$.data.rootId").value(SysResTreeEnum.SYS_RES_WEB_ROOT.getId()));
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
        identity.setSysRoleCode("ADMINISTRATOR");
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
        identity.setSysRoleCode("ADMINISTRATOR");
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
                        {"sysOrgName":"test","sysOrgType":"C"}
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
        identity.setSysRoleCode("ADMINISTRATOR");
        when(sysUserService.getOptById("user")).thenReturn(Optional.of(sysUser));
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
