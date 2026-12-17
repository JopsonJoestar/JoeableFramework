package com.joeableframework.datascope;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.datascope.authorization.DataScopeEnum;
import com.joeableframework.datascope.authorization.DataScopeProvider;
import com.joeableframework.datascope.config.DataScopeAutoConfiguration;
import com.joeableframework.mybatisplus.config.MybatisPlusAutoConfiguration;
import com.joeableframework.security.principal.LoginUserDetails;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.One;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.cursor.Cursor;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.executor.SimpleExecutor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.LocalCacheScope;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.defaults.DefaultSqlSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.sql.DataSource;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataScopeIntegrationTest {

    @AfterEach
    void clearLoginUser() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void appliesScopesAndRestoresNestedRules() {
        try (var app = start(ProviderConfiguration.class)) {
            TestScopeProvider provider = app.getBean(TestScopeProvider.class);
            OrdersFacade facade = app.getBean(OrdersFacade.class);
            OrdersMapper mapper = app.getBean(OrdersMapper.class);
            RecordingExecutor recorder = app.getBean(RecordingExecutor.class);

            LoginUserDetails loginUser = login("U_1", "001");
            provider.set(DataScopeEnum.DEPARTMENT);
            facade.orders();
            assertEquals(OrdersMapper.class.getName() + ".orders", provider.statementId);
            assertSame(loginUser, provider.loginUser);
            facade.originalOr(1);
            facade.joined();
            facade.selfJoin();
            facade.ignoredByMybatisPlus();
            mapper.ignoredByMybatisPlus();
            facade.alternate();
            assertEquals(List.of(
                    "SELECT id FROM orders WHERE orders.sys_org_code = '001' ORDER BY id",
                    "SELECT id FROM orders WHERE (id = ? OR id = 3) AND (orders.sys_org_code = '001') ORDER BY id",
                    "SELECT o.id FROM orders o LEFT JOIN lookup l ON l.id = o.id"
                            + " WHERE o.sys_org_code = '001' ORDER BY o.id",
                    "SELECT root_order.id FROM orders root_order INNER JOIN orders related_order ON related_order.id = 3"
                            + " WHERE root_order.sys_org_code = '001' ORDER BY root_order.id",
                    "SELECT id FROM orders WHERE orders.sys_org_code = '001' ORDER BY id",
                    "SELECT id FROM orders ORDER BY id",
                    "SELECT id FROM orders WHERE orders.alternate_org = '001' ORDER BY id"), recorder.takeSql());

            facade.nested();
            assertThrows(IllegalStateException.class, facade::fail);
            mapper.orders();
            assertEquals(List.of(
                    "SELECT id FROM orders WHERE orders.sys_org_code = '001' ORDER BY id",
                    "SELECT id FROM orders WHERE orders.alternate_org = '001' ORDER BY id",
                    "SELECT id FROM orders WHERE orders.sys_org_code = '001' ORDER BY id",
                    "SELECT id FROM orders ORDER BY id"), recorder.takeSql());

            provider.set(DataScopeEnum.SELF);
            facade.orders();
            provider.set(DataScopeEnum.SUBTREE);
            facade.orders();
            login("U_1", "002006");
            facade.orders();
            String deepestCode = "001".repeat(15) + "999";
            login("U_1", deepestCode);
            facade.orders();
            provider.set(DataScopeEnum.ALL);
            facade.orders();
            assertEquals(1, facade.update(4));
            assertEquals(List.of(
                    "SELECT id FROM orders WHERE orders.create_id = 'U_1' ORDER BY id",
                    "SELECT id FROM orders WHERE orders.sys_org_code LIKE '001%' ORDER BY id",
                    "SELECT id FROM orders WHERE orders.sys_org_code LIKE '002006%' ORDER BY id",
                    "SELECT id FROM orders WHERE orders.sys_org_code LIKE '" + deepestCode + "%' ORDER BY id",
                    "SELECT id FROM orders ORDER BY id",
                    "UPDATE orders SET changed = 1 WHERE id = ?"), recorder.takeSql());
        }
    }

    @Test
    void restrictsOwnerToCurrentOrgBeforeAddingExplicitOrganizations() {
        try (var app = start(ProviderConfiguration.class)) {
            app.getBean(TestScopeProvider.class).set(DataScopeEnum.SELF);
            var facade = app.getBean(OrdersFacade.class);
            var recorder = app.getBean(RecordingExecutor.class);
            login("owner", "001001", Set.of("001003"));
            facade.localPage(new Page<>(1, 1));
            var sql = recorder.takeSql();
            assertEquals(2, sql.size());
            for (String statement : sql) {
                assertTrue(statement.contains("orders.create_id = 'owner' AND orders.sys_org_code = '001001'"), statement);
                assertTrue(statement.contains("OR orders.sys_org_code IN ('001003')"), statement);
            }
            login("owner", "001002");
            facade.localPage(new Page<>(1, 1));
            recorder.takeSql().forEach(statement -> assertTrue(statement.contains("orders.sys_org_code = '001002'")));
            login("owner", null);
            assertTrue(facade.localPage(new Page<>(1, 1)).isEmpty());
            assertTrue(recorder.takeSql().isEmpty());
        }
    }

    @Test
    void matchesLoginOrganizationCodesInQueriesAndPagination() {
        try (var app = start(ProviderConfiguration.class)) {
            TestScopeProvider provider = app.getBean(TestScopeProvider.class);
            OrdersFacade facade = app.getBean(OrdersFacade.class);
            RecordingExecutor recorder = app.getBean(RecordingExecutor.class);
            login("U_1", "Dept-A_1", Set.of("002", "bad code"));
            provider.set(DataScopeEnum.SELF);

            facade.orders();
            facade.originalOr(1);
            Page<Integer> page = new Page<>(2, 1);
            facade.page(page);
            assertEquals(3, page.getTotal());
            String filter = "orders.create_id = 'U_1' OR orders.sys_org_code IN ('002')";
            var sql = recorder.takeSql();
            assertEquals(4, sql.size());
            assertEquals("SELECT id FROM orders WHERE " + filter + " ORDER BY id", sql.get(0));
            assertEquals("SELECT id FROM orders WHERE (id = ? OR id = 3) AND (" + filter + ") ORDER BY id", sql.get(1));
            assertEquals("SELECT COUNT(*) AS total FROM orders WHERE " + filter, sql.get(2));
            assertTrue(sql.get(3).startsWith("SELECT id FROM orders WHERE " + filter + " ORDER BY id LIMIT "));

            provider.statementWithoutExtraOrgCodes = OrdersMapper.class.getName() + ".page";
            facade.page(new Page<>(1, 1));
            sql = recorder.takeSql();
            assertEquals(2, sql.size());
            assertEquals("SELECT COUNT(*) AS total FROM orders WHERE orders.create_id = 'U_1'", sql.get(0));
            assertTrue(sql.get(1).startsWith("SELECT id FROM orders WHERE orders.create_id = 'U_1' ORDER BY id LIMIT "));

            provider.set(DataScopeEnum.DEPARTMENT);
            facade.orders();
            login("U_1", "001", Set.of("Dept-B_2"));
            provider.set(DataScopeEnum.SUBTREE);
            facade.joined();
            provider.set(DataScopeEnum.ALL);
            facade.orders();
            assertEquals(List.of(
                    "SELECT id FROM orders WHERE orders.sys_org_code = 'Dept-A_1'"
                            + " OR orders.sys_org_code IN ('002') ORDER BY id",
                    "SELECT o.id FROM orders o LEFT JOIN lookup l ON l.id = o.id"
                            + " WHERE o.sys_org_code LIKE '001%' OR o.sys_org_code IN ('Dept-B_2') ORDER BY o.id",
                    "SELECT id FROM orders ORDER BY id"), recorder.takeSql());

            provider.set(null);
            assertTrue(facade.orders().isEmpty());
            provider.set(DataScopeEnum.DEPARTMENT);
            login("U_1", null, Set.of("002"));
            Page<Integer> deniedPage = new Page<>(1, 1, 9);
            assertTrue(facade.page(deniedPage).isEmpty());
            assertEquals(0, deniedPage.getTotal());
            SecurityContextHolder.clearContext();
            assertTrue(facade.orders().isEmpty());
            assertTrue(recorder.takeSql().isEmpty());
        }
    }

    @Test
    void resolvesScopeCodes() {
        assertEquals(DataScopeEnum.SELF, DataScopeEnum.fromCode("1"));
        assertEquals(DataScopeEnum.DEPARTMENT, DataScopeEnum.fromCode("2"));
        assertEquals(DataScopeEnum.SUBTREE, DataScopeEnum.fromCode("3"));
        assertEquals(DataScopeEnum.ALL, DataScopeEnum.fromCode("9"));
        assertEquals("9", DataScopeEnum.ALL.getCode());
        assertEquals("本部门及下级", DataScopeEnum.SUBTREE.getLabel());
        assertThrows(IllegalArgumentException.class, () -> DataScopeEnum.fromCode(null));
        assertThrows(IllegalArgumentException.class, () -> DataScopeEnum.fromCode(""));
        assertThrows(IllegalArgumentException.class, () -> DataScopeEnum.fromCode("0"));
    }

    @Test
    void deniesQueriesForInvalidPrincipalValues() {
        try (var app = start(ProviderConfiguration.class)) {
            TestScopeProvider provider = app.getBean(TestScopeProvider.class);
            OrdersFacade facade = app.getBean(OrdersFacade.class);

            provider.set(DataScopeEnum.SUBTREE);
            login("U_1", null);
            assertTrue(facade.orders().isEmpty());
            for (String orgCode : List.of("", "00", "0011", "000", "001000", "001000002",
                    "001%", "001_01", "001".repeat(17))) {
                login("U_1", orgCode);
                assertTrue(facade.orders().isEmpty(), () -> "Expected invalid organization code " + orgCode);
            }

            provider.set(DataScopeEnum.DEPARTMENT);
            login("U_1", "001%");
            assertTrue(facade.orders().isEmpty());

            provider.set(DataScopeEnum.SELF);
            login("x".repeat(65), "001");
            assertTrue(facade.orders().isEmpty());
            assertTrue(app.getBean(RecordingExecutor.class).takeSql().isEmpty());
        }
    }

    @Test
    void keepsJoinAndScopeInPaginationCount() {
        try (var app = start(ProviderConfiguration.class)) {
            login("U_2", "002");
            app.getBean(TestScopeProvider.class).set(DataScopeEnum.DEPARTMENT);
            OrdersFacade facade = app.getBean(OrdersFacade.class);

            Page<Integer> page = new Page<>(2, 2);
            facade.pageLines(page);
            assertEquals(3, page.getTotal());
            var sql = app.getBean(RecordingExecutor.class).takeSql();
            String from = " FROM orders o LEFT JOIN order_line l ON l.order_id = o.id WHERE o.sys_org_code = '002'";
            assertEquals(2, sql.size());
            assertEquals("SELECT COUNT(*) AS total" + from, sql.get(0));
            assertTrue(sql.get(1).startsWith("SELECT l.id" + from + " ORDER BY l.id LIMIT "));
        }
    }

    @Test
    void keepsScopeFirstForCustomPaginationAndRejectsUnsupportedQueries() {
        try (var app = start(ProviderConfiguration.class, CustomChainConfiguration.class)) {
            OrdersFacade facade = app.getBean(OrdersFacade.class);
            var chain = app.getBean(MybatisPlusInterceptor.class).getInterceptors();
            assertEquals(2, chain.size());
            assertEquals(PaginationInnerInterceptor.class, chain.getLast().getClass());
            login("U_1", "001");
            app.getBean(TestScopeProvider.class).set(DataScopeEnum.DEPARTMENT);

            Page<Integer> page = new Page<>(1, 1);
            facade.page(page);
            var recorder = app.getBean(RecordingExecutor.class);
            assertEquals("SELECT COUNT(*) AS total FROM orders WHERE orders.sys_org_code = '001'",
                    recorder.takeSql().getFirst());

            page.setCountId("orders");
            rejects("countId", () -> facade.page(page));
            rejects("Unsupported data-scoped query", facade::nestedSelect);
            rejects("Unsupported data-scoped query", facade::setQuery);
            rejects("Unsupported data-scoped query", facade::derivedQuery);
            rejects("Unsupported data-scoped query", facade::withQuery);
            rejects("Unsupported data-scoped query", facade::rightJoin);
            rejects("require flat result mappings", facade::nestedMapping);
            rejects("did not pass data scope filtering", facade::cursor);
            app.getBean(OrdersMapper.class).orders();
            assertEquals(List.of("SELECT id FROM orders ORDER BY id"), recorder.takeSql());
        }
    }

    @Test
    void rejectsAccessWithoutProviderWhileAllowingExplicitPublicTable() {
        try (var app = start()) {
            login("U_1", "001");
            OrdersFacade facade = app.getBean(OrdersFacade.class);
            assertTrue(facade.orders().isEmpty());
            Page<Integer> page = new Page<>(1, 1, 9);
            assertTrue(facade.page(page).isEmpty());
            assertEquals(0, page.getTotal());
            assertTrue(facade.joinedLookup().isEmpty());
            assertTrue(facade.qualifiedLookup().isEmpty());
            facade.publicLookup();
            facade.qualifiedPublicLookup();
            assertEquals(List.of("SELECT l.id FROM lookup l ORDER BY l.id", "SELECT id FROM archive.lookup ORDER BY id"),
                    app.getBean(RecordingExecutor.class).takeSql());
        }
    }

    private static LoginUserDetails login(String sysUserId, String sysOrgCode) {
        return login(sysUserId, sysOrgCode, Set.of());
    }

    private static LoginUserDetails login(String sysUserId, String sysOrgCode, Set<String> sysOrgCodes) {
        var user = LoginUserDetails.forSession(sysUserId, sysUserId, "Test User", "rights-1", null, sysOrgCode, null, sysOrgCodes,
                "role-1", "OPERATOR", "Operator", Set.of());
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));
        SecurityContextHolder.setContext(context);
        return user;
    }

    private static void rejects(String message, Executable query) {
        Throwable failure = assertThrows(RuntimeException.class, query);
        while (failure.getCause() != null) {
            failure = failure.getCause();
        }
        assertTrue(failure.getMessage().contains(message), failure::toString);
    }

    private static AnnotationConfigApplicationContext start(Class<?>... additionalSources) {
        var app = new AnnotationConfigApplicationContext();
        app.registerBean(DataSource.class, () -> new DriverManagerDataSource());
        for (Class<?> source : additionalSources) {
            app.register(source);
        }
        app.register(TestApplication.class);
        app.refresh();
        return app;
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    @Import({DataScopeAutoConfiguration.class, MybatisPlusAutoConfiguration.class, OrdersFacade.class, AlternateScope.class})
    static class TestApplication {
        @Bean
        MybatisConfiguration mybatisConfiguration(MybatisPlusInterceptor interceptor) {
            ((PaginationInnerInterceptor) interceptor.getInterceptors().getLast()).setDbType(DbType.MYSQL);
            var configuration = new MybatisConfiguration();
            configuration.setLocalCacheScope(LocalCacheScope.STATEMENT);
            configuration.addInterceptor(interceptor);
            configuration.addMapper(OrdersMapper.class);
            return configuration;
        }

        @Bean
        RecordingExecutor recordingExecutor(MybatisConfiguration configuration) {
            return new RecordingExecutor(configuration);
        }

        @Bean
        SqlSession sqlSession(MybatisConfiguration configuration, RecordingExecutor recorder,
                              MybatisPlusInterceptor interceptor) {
            return new DefaultSqlSession(configuration, (Executor) interceptor.plugin(recorder), true);
        }

        @Bean
        OrdersMapper ordersMapper(SqlSession session) {
            return session.getMapper(OrdersMapper.class);
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class ProviderConfiguration {
        @Bean
        TestScopeProvider testScopeProvider() {
            return new TestScopeProvider();
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomChainConfiguration {
        @Bean
        MybatisPlusInterceptor mybatisPlusInterceptor() {
            var interceptor = new MybatisPlusInterceptor();
            interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
            return interceptor;
        }
    }

    static class RecordingExecutor extends SimpleExecutor {
        private final List<String> executedSql = new ArrayList<>();

        RecordingExecutor(MybatisConfiguration configuration) {
            super(configuration, null);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <E> List<E> doQuery(MappedStatement statement, Object parameter, RowBounds rowBounds,
                                   ResultHandler resultHandler, BoundSql boundSql) {
            String sql = record(statement, parameter, rowBounds, resultHandler, boundSql);
            // The stub count lets MyBatis-Plus generate the page query.
            return sql.startsWith("SELECT COUNT(") ? List.of((E) Long.valueOf(3)) : List.of();
        }

        @Override
        public int doUpdate(MappedStatement statement, Object parameter) {
            record(statement, parameter, RowBounds.DEFAULT, null, null);
            return 1;
        }

        @Override
        protected <E> Cursor<E> doQueryCursor(MappedStatement statement, Object parameter, RowBounds rowBounds,
                                              BoundSql boundSql) {
            record(statement, parameter, rowBounds, null, boundSql);
            throw new AssertionError("A data-scoped cursor reached execution");
        }

        private String record(MappedStatement statement, Object parameter, RowBounds rowBounds,
                              ResultHandler<?> resultHandler, BoundSql boundSql) {
            var handler = configuration.newStatementHandler(wrapper, statement, parameter, rowBounds,
                    resultHandler, boundSql);
            String sql = handler.getBoundSql().getSql();
            executedSql.add(sql);
            return sql;
        }

        List<String> takeSql() {
            var sql = List.copyOf(executedSql);
            executedSql.clear();
            return sql;
        }
    }

    static class TestScopeProvider implements DataScopeProvider {
        private DataScopeEnum scope;
        private String statementWithoutExtraOrgCodes;
        private String statementId;
        private LoginUserDetails loginUser;

        void set(DataScopeEnum scope) {
            this.scope = scope;
        }

        @Override
        public DataScopeEnum resolve(String mappedStatementId, LoginUserDetails loginUser) {
            statementId = mappedStatementId;
            this.loginUser = loginUser;
            return scope;
        }

        @Override
        public Set<String> resolveExtraOrgCodes(String mappedStatementId, LoginUserDetails loginUser) {
            return mappedStatementId.equals(statementWithoutExtraOrgCodes)
                    ? Set.of() : DataScopeProvider.super.resolveExtraOrgCodes(mappedStatementId, loginUser);
        }
    }

    @DataScope(ignoreTables = "lookup")
    static class OrdersFacade {
        private final OrdersMapper mapper;
        private final AlternateScope alternateScope;

        OrdersFacade(OrdersMapper mapper, AlternateScope alternateScope) {
            this.mapper = mapper;
            this.alternateScope = alternateScope;
        }

        public List<Integer> orders() {
            return mapper.orders();
        }

        @DataScope(selfWithinOrg = true)
        public List<Integer> localPage(Page<Integer> page) {
            return mapper.page(page);
        }

        @DataScope(orgColumn = "alternate_org")
        public List<Integer> alternate() {
            return mapper.orders();
        }

        public void nested() {
            mapper.orders();
            alternateScope.orders();
            assertThrows(IllegalStateException.class, alternateScope::fail);
            mapper.orders();
        }

        public void fail() {
            alternateScope.fail();
        }

        public List<Integer> originalOr(int id) {
            return mapper.originalOr(id);
        }

        public List<Integer> joined() {
            return mapper.joined();
        }

        public List<Integer> selfJoin() {
            return mapper.selfJoin();
        }

        public List<Integer> ignoredByMybatisPlus() {
            return mapper.ignoredByMybatisPlus();
        }

        public List<Integer> publicLookup() {
            return mapper.publicLookup();
        }

        public List<Integer> joinedLookup() {
            return mapper.joinedLookup();
        }

        public List<Integer> qualifiedLookup() {
            return mapper.qualifiedLookup();
        }

        @DataScope(ignoreTables = "archive.lookup")
        public List<Integer> qualifiedPublicLookup() {
            return mapper.qualifiedLookup();
        }

        public List<Integer> page(Page<Integer> page) {
            return mapper.page(page);
        }

        public List<Integer> pageLines(Page<Integer> page) {
            return mapper.pageLines(page);
        }

        public List<Integer> nestedSelect() {
            return mapper.nestedSelect();
        }

        public List<Integer> setQuery() {
            return mapper.setQuery();
        }

        public List<Integer> derivedQuery() {
            return mapper.derivedQuery();
        }

        public List<Integer> withQuery() {
            return mapper.withQuery();
        }

        public List<Integer> rightJoin() {
            return mapper.rightJoin();
        }

        public List<OrderDetails> nestedMapping() {
            return mapper.nestedMapping();
        }

        public void cursor() throws IOException {
            try (Cursor<Integer> cursor = mapper.cursor()) {
                cursor.iterator().hasNext();
            }
        }

        public int update(int id) {
            return mapper.update(id);
        }
    }

    @DataScope(orgColumn = "alternate_org")
    static class AlternateScope {
        private final OrdersMapper mapper;

        AlternateScope(OrdersMapper mapper) {
            this.mapper = mapper;
        }

        public List<Integer> orders() {
            return mapper.orders();
        }

        public void fail() {
            throw new IllegalStateException("nested invocation failed");
        }
    }

    record OrderDetails(int id, Integer lookupId) {
    }

    @Mapper
    interface OrdersMapper {
        @Select("SELECT id FROM orders ORDER BY id")
        List<Integer> orders();

        @Select("SELECT id FROM orders WHERE id = #{id} OR id = 3 ORDER BY id")
        List<Integer> originalOr(@Param("id") int id);

        @Select("SELECT o.id FROM orders o LEFT JOIN lookup l ON l.id = o.id ORDER BY o.id")
        List<Integer> joined();

        @Select("""
                SELECT root_order.id
                FROM orders root_order
                INNER JOIN orders related_order ON related_order.id = 3
                ORDER BY root_order.id
                """)
        List<Integer> selfJoin();

        @InterceptorIgnore(dataPermission = "true")
        @Select("SELECT id FROM orders ORDER BY id")
        List<Integer> ignoredByMybatisPlus();

        @Select("SELECT l.id FROM lookup l INNER JOIN orders o ON o.id = l.id ORDER BY l.id")
        List<Integer> joinedLookup();

        @Select("SELECT l.id FROM lookup l ORDER BY l.id")
        List<Integer> publicLookup();

        @Select("SELECT id FROM archive.lookup ORDER BY id")
        List<Integer> qualifiedLookup();

        @Select("SELECT id FROM orders ORDER BY id")
        List<Integer> page(Page<Integer> page);

        @Select("SELECT l.id FROM orders o LEFT JOIN order_line l ON l.order_id = o.id ORDER BY l.id")
        List<Integer> pageLines(Page<Integer> page);

        @Select("SELECT id FROM orders WHERE id IN (SELECT id FROM lookup)")
        List<Integer> nestedSelect();

        @Select("SELECT id FROM orders UNION SELECT id FROM lookup")
        List<Integer> setQuery();

        @Select("SELECT id FROM (SELECT id FROM orders) o")
        List<Integer> derivedQuery();

        @Select("WITH visible AS (SELECT id FROM orders) SELECT id FROM visible")
        List<Integer> withQuery();

        @Select("SELECT o.id FROM orders o RIGHT JOIN lookup l ON l.id = o.id")
        List<Integer> rightJoin();

        @Select("SELECT id FROM orders")
        @Results(@Result(property = "lookupId", column = "id", javaType = Integer.class,
                one = @One(select = "lookupById")))
        List<OrderDetails> nestedMapping();

        @Select("SELECT id FROM lookup WHERE id = #{id}")
        Integer lookupById(int id);

        @Select("SELECT id FROM orders")
        Cursor<Integer> cursor();

        @Update("UPDATE orders SET changed = 1 WHERE id = #{id}")
        int update(@Param("id") int id);
    }
}
