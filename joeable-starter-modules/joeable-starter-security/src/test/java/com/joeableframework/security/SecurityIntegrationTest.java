package com.joeableframework.security;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.security.annotation.HasAnyPermission;
import com.joeableframework.security.annotation.HasAnyRole;
import com.joeableframework.security.annotation.HasPermission;
import com.joeableframework.security.annotation.HasRole;
import com.joeableframework.security.annotation.IsAuthenticated;
import com.joeableframework.security.constant.SecurityConstant;
import com.joeableframework.security.handler.SecurityErrorHandler;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.support.GenericWebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class SecurityIntegrationTest {

    private static final String READ_ORDER = "Example:Sales:Order:Read";
    private static final String WRITE_ORDER = "Example:Sales:Order:Write";

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void mapsOneRoleAndReadsOnlyAuthenticatedLoginUsers() {
        Set<String> permissions = new HashSet<>(Set.of(READ_ORDER));
        LoginUserDetails user = loginUser("reader", "OPERATOR", permissions);
        permissions.clear();

        assertEquals("reader", user.getName());
        assertEquals("Reader", user.getSysUserName());
        assertEquals("org-1", user.getSysOrgId());
        assertEquals("001", user.getSysOrgCode());
        assertEquals("Head Office", user.getSysOrgName());
        assertTrue(user.getSysOrgCodes().isEmpty());
        assertEquals("role-1", user.getSysRoleId());
        assertEquals("OPERATOR", user.getSysRoleCode());
        assertEquals("Display Role", user.getSysRoleName());
        assertEquals(Set.of(READ_ORDER), user.getPermissions());
        assertEquals(Set.of("ROLE_OPERATOR", READ_ORDER), user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).collect(Collectors.toSet()));
        assertThrows(IllegalArgumentException.class,
                () -> loginUser("reader", "OPERATOR", Set.of("ROLE_ADMINISTRATOR")));
        assertThrows(IllegalArgumentException.class,
                () -> loginUser("reader", "ROLE_OPERATOR", Set.of()));
        assertThrows(IllegalArgumentException.class,
                () -> loginUser("reader", " ", Set.of()));
        assertTrue(SecurityUtil.getLoginUser().isEmpty());
        assertThrows(AuthenticationException.class, SecurityUtil::requireLoginUser);

        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.unauthenticated(user, null));
        assertTrue(SecurityUtil.getLoginUser().isEmpty());
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken("test", user, user.getAuthorities()));
        assertTrue(SecurityUtil.getLoginUser().isEmpty());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated("reader", null, user.getAuthorities()));
        assertTrue(SecurityUtil.getLoginUser().isEmpty());
        SecurityContextHolder.getContext().setAuthentication(authenticated(user));
        assertSame(user, SecurityUtil.requireLoginUser());
    }

    @Test
    void roundTripsAuthenticatedLoginUserInSecurityContext() throws Exception {
        var extraOrgCodes = new HashSet<>(Set.of("002"));
        var user = LoginUserDetails.forSession("1001", "reader", "Reader", "rights-1", "org-1", "001", "Head Office", extraOrgCodes,
                "role-1", "OPERATOR", "Display Role", Set.of(READ_ORDER));
        extraOrgCodes.clear();
        assertEquals(Set.of("002"), user.getSysOrgCodes());
        assertThrows(UnsupportedOperationException.class, () -> user.getSysOrgCodes().add("003"));
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authenticated(user));

        var serialized = new ByteArrayOutputStream();
        try (var output = new ObjectOutputStream(serialized)) {
            output.writeObject(context);
        }
        try (var input = new ObjectInputStream(new ByteArrayInputStream(serialized.toByteArray()))) {
            var restored = (SecurityContext) input.readObject();
            var authentication = restored.getAuthentication();
            assertTrue(authentication.isAuthenticated());
            assertEquals(user, authentication.getPrincipal());
            assertEquals(Set.of("002"), ((LoginUserDetails) authentication.getPrincipal()).getSysOrgCodes());
            assertEquals(user.getAuthorities(), authentication.getAuthorities());
        }
    }

    @Test
    void erasesCredentialsAndRejectsPasswordOnlyPrincipalAsSession() throws Exception {
        try (var app = start(WebApplicationType.NONE)) {
            var encoder = app.getBean(PasswordEncoder.class);
            String password = "fixture-login-password";
            String hash = encoder.encode(password);
            var user = LoginUserDetails.forPasswordAuthentication("1001", "reader", "Reader", hash, true, true);
            assertFalse(JsonMapper.builder().build().writeValueAsString(user).contains(hash));
            assertFalse(user.toString().contains(hash));

            var provider = new DaoAuthenticationProvider(username -> user);
            provider.setPasswordEncoder(encoder);
            Authentication authentication = new ProviderManager(provider)
                    .authenticate(UsernamePasswordAuthenticationToken.unauthenticated("reader", password));
            assertTrue(authentication.isAuthenticated());
            assertSame(user, authentication.getPrincipal());
            assertEquals("reader", authentication.getName());
            assertNull(authentication.getCredentials());
            assertNull(user.getPassword());

            SecurityContextHolder.getContext().setAuthentication(authentication);
            assertTrue(SecurityUtil.getLoginUser().isEmpty());
            assertThrows(AuthenticationException.class, app.getBean(Orders.class)::identity);
        }
    }

    @Test
    void providesMethodAuthorizationAndPasswordEncodingWithoutServlet() {
        try (var app = start(WebApplicationType.NONE)) {
            assertTrue(app.getBeansOfType(SecurityErrorHandler.class).isEmpty());
            var encoder = app.getBean(PasswordEncoder.class);
            assertTrue(encoder.encode("fixture-password").startsWith("{bcrypt}"));
            var orders = app.getBean(Orders.class);
            assertThrows(AuthenticationException.class, orders::identity);
            SecurityContextHolder.getContext().setAuthentication(authenticated(loginUser("reader", "OPERATOR", Set.of(READ_ORDER))));
            assertEquals("reader", orders.read());
        }
    }

    @Test
    void servletWithoutSecurityWebKeepsMethodAuthorizationOnly() throws Exception {
        try (var loader = new FilteredClassLoader("org.springframework.security.web")) {
            new WebApplicationContextRunner().withClassLoader(loader).withUserConfiguration(TestApplication.class)
                    .run(context -> {
                        assertFalse(context.containsBean("joeableSecurityErrorHandler"));
                        assertFalse(context.containsBean("joeableSecurityExceptionHandler"));
                        var orders = context.getBean(Orders.class);
                        assertThrows(AuthenticationException.class, orders::identity);
                        SecurityContextHolder.getContext().setAuthentication(
                                authenticated(loginUser("reader", "OPERATOR", Set.of())));
                        assertThrows(AccessDeniedException.class, orders::read);
                    });
        }
    }

    @Test
    void authorizesMethodsAndRendersMvcErrorsWithoutAddingAFilterChain() throws Exception {
        try (var app = start(WebApplicationType.SERVLET)) {
            assertTrue(app.getBeansOfType(SecurityFilterChain.class).isEmpty());
            assertTrue(app.getBeansOfType(UserDetailsService.class).isEmpty());
            PasswordEncoder encoder = app.getBean(PasswordEncoder.class);
            String encoded = encoder.encode("fixture-password");
            assertTrue(encoded.startsWith("{bcrypt}"));
            assertTrue(encoder.matches("fixture-password", encoded));

            var mvc = MockMvcBuilders.webAppContextSetup((WebApplicationContext) app).build();
            var mapper = app.getBean(JsonMapper.class);
            Orders orders = app.getBean(Orders.class);
            OperatorOrders operatorOrders = app.getBean(OperatorOrders.class);

            assertError(mapper, mvc.perform(get("/fixture/orders")).andReturn().getResponse(), 4001);
            assertThrows(AuthenticationException.class, orders::identity);
            assertEquals("001", SecurityConstant.ADMINISTRATOR);
            for (String ordinary : List.of("ADMINISTRATOR", "001001", "001002001")) {
                SecurityContextHolder.getContext().setAuthentication(authenticated(loginUser("reader", ordinary, Set.of())));
                assertThrows(AccessDeniedException.class, orders::read);
                assertThrows(AccessDeniedException.class, orders::administrator);
            }
            LoginUserDetails admin = loginUser("admin", SecurityConstant.ADMINISTRATOR, Set.of());
            assertEquals("ROLE_001", admin.getAuthorities().getFirst().getAuthority());
            SecurityContextHolder.getContext().setAuthentication(
                    UsernamePasswordAuthenticationToken.authenticated("admin", null, admin.getAuthorities()));
            assertThrows(AuthenticationException.class, orders::read);

            SecurityContextHolder.getContext().setAuthentication(authenticated(loginUser("reader", "OPERATOR", Set.of(READ_ORDER))));
            assertEquals("reader", orders.identity());
            assertEquals("reader", orders.read());
            assertEquals("reader", orders.readOrWrite());
            assertEquals("reader", orders.operatorOrReviewer());
            assertEquals("reader", operatorOrders.read());
            assertThrows(AccessDeniedException.class, operatorOrders::list);
            assertThrows(AccessDeniedException.class, orders::administrator);

            SecurityContextHolder.getContext().setAuthentication(authenticated(loginUser("reviewer", "REVIEWER", Set.of(WRITE_ORDER))));
            assertEquals("reviewer", orders.readOrWrite());
            assertEquals("reviewer", orders.operatorOrReviewer());
            assertThrows(AccessDeniedException.class, orders::read);

            SecurityContextHolder.getContext().setAuthentication(authenticated(loginUser("viewer", "OPERATOR", Set.of("Example:Sales:Order:READ"))));
            assertError(mapper, mvc.perform(get("/fixture/orders")).andReturn().getResponse(), 4003);
            assertThrows(AccessDeniedException.class, orders::readOrWrite);

            SecurityContextHolder.getContext().setAuthentication(authenticated(admin));
            assertEquals("admin", orders.read());
            assertEquals("admin", orders.readOrWrite());
            assertEquals("admin", orders.administrator());
            assertThrows(AccessDeniedException.class, orders::operatorOrReviewer);
            assertThrows(AccessDeniedException.class, operatorOrders::read);
            assertThrows(AccessDeniedException.class, orders::emptyPermissions);
            assertThrows(AccessDeniedException.class, orders::emptyRoles);
            assertError(mapper, mvc.perform(get("/fixture/business")).andReturn().getResponse(), 4004);
        }
    }

    @Test
    void reusesJsonErrorsInAnApplicationFilterChainAndAcceptsItsEncoder() throws Exception {
        try (var app = start(WebApplicationType.SERVLET, ApplicationSecurity.class)) {
            assertSame(app.getBean("applicationPasswordEncoder"), app.getBean(PasswordEncoder.class));
            assertEquals(1, app.getBeansOfType(SecurityFilterChain.class).size());
            var mvc = MockMvcBuilders.webAppContextSetup((WebApplicationContext) app)
                    .addFilters(app.getBean("springSecurityFilterChain", Filter.class))
                    .build();
            var mapper = app.getBean(JsonMapper.class);

            assertError(mapper, mvc.perform(get("/fixture/orders")).andReturn().getResponse(), 4001);
            assertError(mapper, mvc.perform(get("/fixture/orders")
                    .headers(basic("reader", "wrong"))).andReturn().getResponse(), 4001);
            assertError(mapper, mvc.perform(get("/fixture/admin-path")
                    .headers(basic("reader", "fixture-password"))).andReturn().getResponse(), 4003);
            assertError(mapper, mvc.perform(get("/fixture/orders")
                    .headers(basic("viewer", "fixture-password"))).andReturn().getResponse(), 4003);
            var success = mvc.perform(get("/fixture/orders").headers(basic("reader", "fixture-password")))
                    .andReturn().getResponse();
            assertEquals(200, success.getStatus());
            assertEquals("reader", success.getContentAsString());

            var simpleLogin = mvc.perform(get("/fixture/identity").headers(basic("simple", "fixture-password")))
                    .andReturn().getResponse();
            assertEquals(200, simpleLogin.getStatus());
            assertEquals("simple", simpleLogin.getContentAsString());
            assertError(mapper, mvc.perform(get("/fixture/orders")
                    .headers(basic("simple", "fixture-password"))).andReturn().getResponse(), 4003);
            assertError(mapper, mvc.perform(get("/fixture/admin-role")
                    .headers(basic("simple", "fixture-password"))).andReturn().getResponse(), 4003);
        }
    }

    @Test
    void createsLoginUserWithoutOrganizationRoleOrPermissions() {
        var user = LoginUserDetails.forSession("1002", "simple", "Simple User");
        assertEquals("1002", user.getSysUserId());
        assertEquals("simple", user.getName());
        assertEquals("Simple User", user.getSysUserName());
        assertNull(user.getSysOrgId());
        assertNull(user.getSysOrgCode());
        assertNull(user.getSysOrgName());
        assertTrue(user.getSysOrgCodes().isEmpty());
        assertNull(user.getSysRoleId());
        assertNull(user.getSysRoleCode());
        assertNull(user.getSysRoleName());
        assertTrue(user.getPermissions().isEmpty());
        assertTrue(user.getAuthorities().isEmpty());
    }

    @Test
    void mapsRoleCodeAndDisplayName() {
        var user = LoginUserDetails.forSession("1001", "reader", "Reader", null, null, "001", null, Set.of(),
                null, "OPERATOR", "Operator", Set.of());
        assertEquals("001", user.getSysOrgCode());
        assertTrue(user.getSysOrgCodes().isEmpty());
        assertEquals("OPERATOR", user.getSysRoleCode());
        assertEquals("Operator", user.getSysRoleName());
        assertEquals("ROLE_OPERATOR", user.getAuthorities().getFirst().getAuthority());
    }

    private static ConfigurableApplicationContext start(WebApplicationType webType, Class<?>... configurations) {
        var application = new SpringApplicationBuilder(TestApplication.class)
                .sources(configurations)
                .web(webType)
                .properties("spring.main.banner-mode=off", "logging.level.root=WARN",
                        "logging.file.name=", "logging.file.path=", "server.tomcat.accesslog.enabled=false");
        if (webType == WebApplicationType.SERVLET) {
            application.contextFactory(type -> new GenericWebApplicationContext(new MockServletContext()));
        }
        return application.run();
    }

    private static void assertError(JsonMapper mapper, MockHttpServletResponse response,
                                    int expectedResultCode)
            throws Exception {
        assertEquals(200, response.getStatus(), response.getContentAsString());
        assertEquals("no-store", response.getHeader(HttpHeaders.CACHE_CONTROL));
        assertTrue(response.getContentType().startsWith("application/json"));
        var json = mapper.readTree(response.getContentAsByteArray());
        assertEquals(expectedResultCode, json.path("code").asInt());
        assertTrue(json.path("data").isNull());
        assertTrue(json.path("message").isString());
    }

    private static LoginUserDetails loginUser(String sysUserCode, String sysRoleCode, Set<String> permissions) {
        return LoginUserDetails.forSession("1001", sysUserCode, "Reader", "rights-1", "org-1", "001", "Head Office", Set.of(),
                "role-1", sysRoleCode, "Display Role", permissions);
    }

    private static Authentication authenticated(LoginUserDetails user) {
        return UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities());
    }

    private static HttpHeaders basic(String sysUserCode, String password) {
        var headers = new HttpHeaders();
        headers.setBasicAuth(sysUserCode, password);
        return headers;
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    @Import({Orders.class, OperatorOrders.class, Endpoints.class})
    static class TestApplication {
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebSecurity
    static class ApplicationSecurity {

        @Bean
        PasswordEncoder applicationPasswordEncoder() {
            return new BCryptPasswordEncoder(4);
        }

        @Bean
        SecurityFilterChain applicationChain(HttpSecurity http, SecurityErrorHandler errors, PasswordEncoder encoder)
                throws Exception {
            String passwordHash = encoder.encode("fixture-password");
            http.authenticationProvider(new AuthenticationProvider() {
                @Override
                public Authentication authenticate(Authentication authentication) {
                    String code = authentication.getName();
                    if (!Set.of("reader", "viewer", "simple").contains(code)
                            || !encoder.matches(String.valueOf(authentication.getCredentials()), passwordHash)) {
                        throw new BadCredentialsException("Bad credentials");
                    }
                    if (code.equals("simple")) {
                        return authenticated(LoginUserDetails.forSession("1002", code, "Simple User"));
                    }
                    Set<String> permissions = code.equals("reader") ? Set.of(READ_ORDER) : Set.of();
                    return authenticated(loginUser(code, "OPERATOR", permissions));
                }

                @Override
                public boolean supports(Class<?> authenticationType) {
                    return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authenticationType);
                }
            });
            http.authorizeHttpRequests(requests -> requests
                        .requestMatchers("/fixture/admin-path").hasRole(SecurityConstant.ADMINISTRATOR)
                        .anyRequest().authenticated())
                    .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(errors).accessDeniedHandler(errors))
                    .httpBasic(basic -> basic.authenticationEntryPoint(errors));
            return http.build();
        }
    }

    // 过滤类路径测试中的代理由独立类加载器创建，需要能访问被代理类型。
    public static class Orders {
        @IsAuthenticated
        public String identity() {
            return SecurityUtil.requireLoginUser().getSysUserCode();
        }

        @HasPermission(READ_ORDER)
        public String read() {
            return SecurityUtil.requireLoginUser().getSysUserCode();
        }

        @HasAnyPermission({READ_ORDER, WRITE_ORDER})
        public String readOrWrite() {
            return SecurityUtil.requireLoginUser().getSysUserCode();
        }

        @HasRole(SecurityConstant.ADMINISTRATOR)
        public String administrator() {
            return SecurityUtil.requireLoginUser().getSysUserCode();
        }

        @HasAnyRole({"OPERATOR", "REVIEWER"})
        public String operatorOrReviewer() {
            return SecurityUtil.requireLoginUser().getSysUserCode();
        }

        @HasAnyPermission({})
        public void emptyPermissions() {
        }

        @HasAnyRole({})
        public void emptyRoles() {
        }
    }

    @HasRole("OPERATOR")
    @HasPermission("Example:Sales:Order:List")
    public static class OperatorOrders {
        @HasPermission(READ_ORDER)
        public String read() {
            return SecurityUtil.requireLoginUser().getSysUserCode();
        }

        public String list() {
            return SecurityUtil.requireLoginUser().getSysUserCode();
        }
    }

    @RestController
    static class Endpoints {
        private final Orders orders;

        Endpoints(Orders orders) {
            this.orders = orders;
        }

        @GetMapping("/fixture/orders")
        String orders() {
            return orders.read();
        }

        @GetMapping("/fixture/identity")
        String identity() {
            return orders.identity();
        }

        @GetMapping("/fixture/admin-role")
        String adminRole() {
            return orders.administrator();
        }

        @GetMapping("/fixture/admin-path")
        String adminPath() {
            return "restricted";
        }

        @GetMapping("/fixture/business")
        String business() {
            throw new BusinessException(ResultCode.RESOURCE_NOT_FOUND);
        }
    }
}
