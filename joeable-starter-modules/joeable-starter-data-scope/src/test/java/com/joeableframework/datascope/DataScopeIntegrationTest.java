package com.joeableframework.datascope;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.datascope.authorization.DataScopeEnum;
import com.joeableframework.datascope.authorization.DataScopeGrant;
import com.joeableframework.datascope.authorization.DataScopeProvider;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.One;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.cursor.Cursor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataScopeIntegrationTest {

    @Test
    void appliesGrantsAndRestoresNestedRules() {
        try (var app = start(ProviderConfiguration.class)) {
            TestGrant provider = app.getBean(TestGrant.class);
            OrdersFacade facade = app.getBean(OrdersFacade.class);
            OrdersMapper mapper = app.getBean(OrdersMapper.class);

            provider.set(new DataScopeGrant(DataScopeEnum.DEPARTMENT, Set.of("A"), null));
            assertEquals(List.of(1, 2), facade.orders());
            assertEquals(OrdersMapper.class.getName() + ".orders", provider.statementId);
            assertEquals(List.of(1), facade.originalOr(1));
            assertEquals(List.of(1, 2), facade.joined());
            assertEquals(List.of(1, 2), facade.selfJoin());
            assertEquals(List.of(1, 2), facade.ignoredByMybatisPlus());
            assertEquals(List.of(1, 2, 3, 4), mapper.ignoredByMybatisPlus());
            Page<Integer> page = new Page<>(1, 1);
            assertEquals(List.of(1), facade.page(page));
            assertEquals(2, page.getTotal());
            assertEquals(List.of(3), facade.alternate());
            assertEquals(List.of(List.of(1, 2), List.of(3), List.of(1, 2)), facade.nested());
            assertThrows(IllegalStateException.class, facade::fail);
            assertEquals(List.of(1, 2, 3, 4), mapper.orders());

            provider.set(new DataScopeGrant(DataScopeEnum.SELF, Set.of(), "U_1"));
            assertEquals(List.of(2, 4), facade.orders());

            provider.set(new DataScopeGrant(DataScopeEnum.SUBTREE, Set.of("A", "A_01"), null));
            assertEquals(List.of(1, 2, 4), facade.orders());
            Page<Integer> subtreePage = new Page<>(1, 1);
            assertEquals(List.of(1), facade.page(subtreePage));
            assertEquals(3, subtreePage.getTotal());

            provider.set(new DataScopeGrant(DataScopeEnum.ALL, Set.of(), null));
            assertEquals(List.of(1, 2, 3, 4), facade.orders());

            provider.set(new DataScopeGrant(DataScopeEnum.SELF, Set.of(), null));
            assertTrue(facade.orders().isEmpty());
            provider.set(new DataScopeGrant(DataScopeEnum.DEPARTMENT, Set.of(), null));
            Page<Integer> emptyPage = new Page<>(1, 1, 9);
            assertTrue(facade.page(emptyPage).isEmpty());
            assertEquals(0, emptyPage.getTotal());
            provider.set(new DataScopeGrant(DataScopeEnum.SUBTREE, null, null));
            assertTrue(facade.orders().isEmpty());
            assertEquals(List.of(1, 2, 3, 4), facade.publicLookup());
            assertTrue(facade.joinedLookup().isEmpty());

            provider.set(DataScopeEnum.fromValue("unknown")
                    .map(dataScope -> new DataScopeGrant(dataScope, Set.of(), null))
                    .orElse(null));
            assertTrue(facade.orders().isEmpty());
            assertEquals(1, facade.update(4));
            assertEquals(1, mapper.changed());
        }
    }

    @Test
    void resolvesScopeCodesAndRejectsInvalidGrants() {
        assertEquals(DataScopeEnum.SELF, DataScopeEnum.fromValue("1").orElseThrow());
        assertEquals(DataScopeEnum.DEPARTMENT, DataScopeEnum.fromValue("2").orElseThrow());
        assertEquals(DataScopeEnum.SUBTREE, DataScopeEnum.fromValue("3").orElseThrow());
        assertEquals(DataScopeEnum.ALL, DataScopeEnum.fromValue("9").orElseThrow());
        assertEquals("9", DataScopeEnum.ALL.getValue());
        assertEquals("部门及下级", DataScopeEnum.SUBTREE.getLabel());
        assertTrue(DataScopeEnum.fromValue(null).isEmpty());
        assertTrue(DataScopeEnum.fromValue("").isEmpty());
        assertTrue(DataScopeEnum.fromValue("0").isEmpty());

        assertThrows(IllegalArgumentException.class,
                () -> new DataScopeGrant(null, Set.of(), null));
        assertThrows(IllegalArgumentException.class,
                () -> new DataScopeGrant(DataScopeEnum.SELF, Set.of("A"), "U_1"));
        assertThrows(IllegalArgumentException.class,
                () -> new DataScopeGrant(DataScopeEnum.DEPARTMENT, Set.of("A", "B"), null));
        assertThrows(IllegalArgumentException.class,
                () -> new DataScopeGrant(DataScopeEnum.DEPARTMENT, Set.of("A"), "U_1"));
        assertThrows(IllegalArgumentException.class,
                () -> new DataScopeGrant(DataScopeEnum.SUBTREE, Set.of("A"), "U_1"));
        assertThrows(IllegalArgumentException.class,
                () -> new DataScopeGrant(DataScopeEnum.ALL, Set.of("A"), null));
        assertThrows(IllegalArgumentException.class,
                () -> new DataScopeGrant(DataScopeEnum.ALL, Set.of(), "U_1"));
        assertThrows(IllegalArgumentException.class,
                () -> new DataScopeGrant(DataScopeEnum.DEPARTMENT, Set.of("A B"), null));
        assertThrows(IllegalArgumentException.class,
                () -> new DataScopeGrant(DataScopeEnum.SELF, Set.of(), "x".repeat(65)));
    }

    @Test
    void countsAllAuthorizedJoinRowsInPagination() {
        try (var app = start(ProviderConfiguration.class)) {
            var jdbc = app.getBean(JdbcTemplate.class);
            jdbc.execute("CREATE TABLE order_line (id INT PRIMARY KEY, order_id INT NOT NULL)");
            jdbc.execute("INSERT INTO order_line (id, order_id) VALUES (11, 1), (31, 3), (32, 3), (33, 3)");
            app.getBean(TestGrant.class).set(new DataScopeGrant(DataScopeEnum.DEPARTMENT, Set.of("A_010"), null));
            OrdersFacade facade = app.getBean(OrdersFacade.class);

            Page<Integer> firstPage = new Page<>(1, 2);
            assertEquals(List.of(31, 32), facade.pageLines(firstPage));
            assertEquals(3, firstPage.getTotal());

            Page<Integer> secondPage = new Page<>(2, 2);
            assertEquals(List.of(33), facade.pageLines(secondPage));
            assertEquals(3, secondPage.getTotal());
        }
    }

    @Test
    void keepsScopeFirstForCustomPaginationAndRejectsUnsupportedQueries() {
        try (var app = start(ProviderConfiguration.class, CustomChainConfiguration.class)) {
            OrdersFacade facade = app.getBean(OrdersFacade.class);
            var chain = app.getBean(MybatisPlusInterceptor.class).getInterceptors();
            assertEquals(2, chain.size());
            assertEquals(PaginationInnerInterceptor.class, chain.getLast().getClass());
            app.getBean(TestGrant.class).set(new DataScopeGrant(DataScopeEnum.DEPARTMENT, Set.of("A"), null));

            Page<Integer> page = new Page<>(1, 1);
            assertEquals(List.of(1), facade.page(page));
            assertEquals(2, page.getTotal());

            page.setCountId("orders");
            rejects("countId", () -> facade.page(page));
            rejects("Unsupported data-scoped query", facade::nestedSelect);
            rejects("Unsupported data-scoped query", facade::setQuery);
            rejects("Unsupported data-scoped query", facade::derivedQuery);
            rejects("Unsupported data-scoped query", facade::withQuery);
            rejects("Unsupported data-scoped query", facade::rightJoin);
            rejects("require flat result mappings", facade::nestedMapping);
            rejects("did not pass data scope filtering", facade::cursor);
            assertEquals(List.of(1, 2, 3, 4), app.getBean(OrdersMapper.class).orders());
        }
    }

    @Test
    void rejectsAccessWithoutProviderWhileAllowingExplicitPublicTable() {
        try (var app = start()) {
            OrdersFacade facade = app.getBean(OrdersFacade.class);
            assertTrue(facade.orders().isEmpty());
            Page<Integer> page = new Page<>(1, 1, 9);
            assertTrue(facade.page(page).isEmpty());
            assertEquals(0, page.getTotal());
            assertEquals(List.of(1, 2, 3, 4), facade.publicLookup());
            assertTrue(facade.qualifiedLookup().isEmpty());
            assertEquals(List.of(1, 2, 3, 4), facade.qualifiedPublicLookup());
        }
    }

    private static void rejects(String message, Executable query) {
        Throwable failure = assertThrows(RuntimeException.class, query);
        while (failure.getCause() != null) {
            failure = failure.getCause();
        }
        assertTrue(failure.getMessage().contains(message), failure::toString);
    }

    private static ConfigurableApplicationContext start(Class<?>... additionalSources) {
        var app = new SpringApplicationBuilder(TestApplication.class)
                .sources(additionalSources)
                .web(WebApplicationType.NONE)
                .properties("spring.main.banner-mode=off", "spring.datasource.url=jdbc:h2:mem:" + UUID.randomUUID(),
                        "logging.level.root=WARN", "logging.file.path=")
                .run();
        var jdbc = app.getBean(JdbcTemplate.class);
        jdbc.execute("CREATE TABLE orders (id INT PRIMARY KEY, sys_org_code VARCHAR(64), create_id VARCHAR(64), "
                + "alternate_org VARCHAR(64), changed INT DEFAULT 0)");
        jdbc.execute("INSERT INTO orders (id, sys_org_code, create_id, alternate_org) VALUES "
                + "(1, 'A', 'U_2', 'X'), (2, 'A', 'U_1', 'X'), (3, 'A_010', 'U_2', 'A'), (4, 'A_01', 'U_1', 'X')");
        jdbc.execute("CREATE TABLE lookup (id INT PRIMARY KEY)");
        jdbc.execute("INSERT INTO lookup VALUES (1), (2), (3), (4)");
        return app;
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    @MapperScan(basePackageClasses = DataScopeIntegrationTest.class, annotationClass = Mapper.class)
    @Import({OrdersFacade.class, AlternateScope.class})
    static class TestApplication {
    }

    @Configuration(proxyBeanMethods = false)
    static class ProviderConfiguration {
        @Bean
        TestGrant testGrant() {
            return new TestGrant();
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

    static class TestGrant implements DataScopeProvider {
        private DataScopeGrant grant;
        private String statementId;

        void set(DataScopeGrant grant) {
            this.grant = grant;
        }

        @Override
        public DataScopeGrant resolve(String mappedStatementId) {
            statementId = mappedStatementId;
            return grant;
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

        @DataScope(orgColumn = "alternate_org")
        public List<Integer> alternate() {
            return mapper.orders();
        }

        @Transactional
        public List<List<Integer>> nested() {
            List<Integer> before = mapper.orders();
            List<Integer> nested = alternateScope.orders();
            assertThrows(IllegalStateException.class, alternateScope::fail);
            return List.of(before, nested, mapper.orders());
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

        @DataScope(ignoreTables = "PUBLIC.lookup")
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

        @Select("SELECT id FROM PUBLIC.lookup ORDER BY id")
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

        @Select("SELECT changed FROM orders WHERE id = 4")
        int changed();
    }
}
