package com.joeableframework.mybatisplus.service;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.exceptions.MybatisPlusException;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.inner.BlockAttackInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.core.security.LoginUserIdProvider;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import lombok.Getter;
import org.apache.ibatis.exceptions.TooManyResultsException;
import org.apache.ibatis.executor.BatchResult;
import org.apache.ibatis.session.RowBounds;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionAttribute;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CrudServiceTest {

    private final TestMapper mapper = mock(TestMapper.class);
    private final ICrudService<TestEntity> service = new TestService(mapper);

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    @SuppressWarnings("unchecked")
    void inheritedOperationsKeepTransactionBoundariesForBothProxyTypes(boolean classProxy) {
        new MybatisConfiguration().addMapper(TestMapper.class);
        var manager = mock(PlatformTransactionManager.class);
        when(manager.getTransaction(any())).thenAnswer(invocation -> {
            TransactionAttribute attribute = invocation.getArgument(0);
            assertThat(attribute.rollbackOn(new Exception())).isTrue();
            return new SimpleTransactionStatus();
        });
        var transactions = new TransactionInterceptor();
        transactions.setTransactionManager(manager);
        transactions.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
        var factory = new ProxyFactory();
        factory.setTarget(new TestService(mapper));
        factory.setInterfaces(ICrudService.class);
        factory.setProxyTargetClass(classProxy);
        factory.addAdvice(transactions);
        var proxy = (ICrudService<TestEntity>) factory.getProxy();
        assertThat(proxy instanceof TestService).isEqualTo(classProxy);

        var condition = Wrappers.<TestEntity>query();
        var entity = new TestEntity();
        when(mapper.selectOne(condition, false)).thenReturn(entity);
        assertThat(proxy.getOneOpt(condition, false)).contains(entity);
        verifyNoInteractions(manager);

        // 让原生实现执行空批次和非法容量分支，不创建数据库连接。
        assertThat(proxy.saveBatch(List.of(), 2)).isFalse();
        assertThat(proxy.saveOrUpdateBatch(List.of(), 2)).isFalse();
        assertThat(proxy.updateBatchById(List.of(), 2)).isFalse();
        verify(manager, times(3)).commit(any());
        assertThatThrownBy(() -> proxy.saveBatch(List.of(entity), 0)).isInstanceOf(MybatisPlusException.class);
        verify(manager).rollback(any());
    }

    @Test
    void findsEntityByIdOrReturnsEmpty() {
        var entity = new TestEntity();
        when(mapper.selectById("existing-id")).thenReturn(entity);

        assertThat(service.getOptById("existing-id")).contains(entity);
        assertThat(service.getOptById("missing-id")).isEmpty();
    }

    @Test
    void skipsMapperForEmptyIdCollections() {
        assertThat(service.listByIds(null)).isEmpty();
        assertThat(service.listByIds(List.of())).isEmpty();

        verifyNoInteractions(mapper);
    }

    @Test
    void listsEntitiesByIds() {
        var ids = List.of("existing-id", "missing-id");
        var entity = new TestEntity();
        when(mapper.selectByIds(ids)).thenReturn(List.of(entity));

        assertThat(service.listByIds(ids)).containsExactly(entity);
    }

    @Test
    void saveKeepsGeneratedIdOnInputEntity() {
        var entity = new TestEntity();
        when(mapper.insert(entity)).thenAnswer(invocation -> {
            TestEntity inserted = invocation.getArgument(0);
            inserted.id = "generated-id";
            return 1;
        });

        assertThat(service.save(entity)).isTrue();
        assertThat(entity.id).isEqualTo("generated-id");
    }

    @Test
    void saveOrUpdateReturnsNativeResultAndPropagatesFailures() {
        var entity = new TestEntity();
        var failure = new IllegalStateException("save or update failed");
        when(mapper.insertOrUpdate(entity)).thenReturn(true, false).thenThrow(failure);

        assertThat(service.saveOrUpdate(entity)).isTrue();
        assertThat(service.saveOrUpdate(entity)).isFalse();
        assertThatThrownBy(() -> service.saveOrUpdate(entity)).isSameAs(failure);
    }

    @Test
    void reportsSingleRowWriteResults() {
        var entity = new TestEntity();
        when(mapper.insert(entity)).thenReturn(0);
        when(mapper.updateById(entity)).thenReturn(1, 0);
        when(mapper.deleteById("existing-id")).thenReturn(1, 0);

        assertThat(service.save(entity)).isFalse();
        assertThat(service.updateById(entity)).isTrue();
        assertThat(service.updateById(entity)).isFalse();
        assertThat(service.deleteById("existing-id")).isTrue();
        assertThat(service.deleteById("existing-id")).isFalse();
    }

    @Test
    void delegatesBooleanBatchMethodsWithDefaultBatchSize() {
        ICrudService<TestEntity> batchService = spy(new TestService(mapper));
        var entities = List.of(new TestEntity());
        doReturn(true).when(batchService).saveBatch(entities, 1000);
        doReturn(false).when(batchService).updateBatchById(entities, 1000);
        doReturn(true).when(batchService).saveOrUpdateBatch(entities, 1000);

        assertThat(batchService.saveBatch(entities)).isTrue();
        assertThat(batchService.updateBatchById(entities)).isFalse();
        assertThat(batchService.saveOrUpdateBatch(entities)).isTrue();
        verify(batchService).saveBatch(entities, 1000);
        verify(batchService).updateBatchById(entities, 1000);
        verify(batchService).saveOrUpdateBatch(entities, 1000);
    }

    @Test
    void propagatesBooleanBatchFailures() {
        ICrudService<TestEntity> batchService = spy(new TestService(mapper));
        var entities = List.of(new TestEntity());
        var failure = new IllegalStateException("batch write failed");
        doThrow(failure).when(batchService).saveBatch(entities, 1000);
        doThrow(failure).when(batchService).updateBatchById(entities, 1000);
        doThrow(failure).when(batchService).saveOrUpdateBatch(entities, 1000);

        assertThatThrownBy(() -> batchService.saveBatch(entities)).isSameAs(failure);
        assertThatThrownBy(() -> batchService.updateBatchById(entities)).isSameAs(failure);
        assertThatThrownBy(() -> batchService.saveOrUpdateBatch(entities)).isSameAs(failure);
    }

    @Test
    void returnsBatchSaveResultsWithDefaultAndCustomBatchSizes() {
        var entities = List.of(new TestEntity());
        var defaultResults = List.of(mock(BatchResult.class));
        var customResults = List.of(mock(BatchResult.class));
        when(mapper.insert(entities, 1000)).thenReturn(defaultResults);
        when(mapper.insert(entities, 2)).thenReturn(customResults);

        assertThat(service.saveBatchResults(entities)).isSameAs(defaultResults);
        assertThat(service.saveBatchResults(entities, 2)).isSameAs(customResults);
    }

    @Test
    void returnsBatchUpdateResultsWithDefaultAndCustomBatchSizes() {
        var entities = List.of(new TestEntity());
        var defaultResults = List.of(mock(BatchResult.class));
        var customResults = List.of(mock(BatchResult.class));
        when(mapper.updateById(entities, 1000)).thenReturn(defaultResults);
        when(mapper.updateById(entities, 2)).thenReturn(customResults);

        assertThat(service.updateBatchResultsById(entities)).isSameAs(defaultResults);
        assertThat(service.updateBatchResultsById(entities, 2)).isSameAs(customResults);
    }

    @Test
    void returnsBatchSaveOrUpdateResultsWithDefaultAndCustomBatchSizes() {
        var entities = List.of(new TestEntity());
        var defaultResults = List.of(mock(BatchResult.class));
        var customResults = List.of(mock(BatchResult.class));
        when(mapper.insertOrUpdate(entities, 1000)).thenReturn(defaultResults);
        when(mapper.insertOrUpdate(entities, 2)).thenReturn(customResults);

        assertThat(service.saveOrUpdateBatchResults(entities)).isSameAs(defaultResults);
        assertThat(service.saveOrUpdateBatchResults(entities, 2)).isSameAs(customResults);
    }

    @Test
    void propagatesBatchMapperFailures() {
        var entities = List.of(new TestEntity());
        var failure = new IllegalStateException("batch write failed");
        when(mapper.insert(entities, 1000)).thenThrow(failure);
        when(mapper.updateById(entities, 1000)).thenThrow(failure);
        when(mapper.insertOrUpdate(entities, 1000)).thenThrow(failure);

        assertThatThrownBy(() -> service.saveBatchResults(entities)).isSameAs(failure);
        assertThatThrownBy(() -> service.updateBatchResultsById(entities)).isSameAs(failure);
        assertThatThrownBy(() -> service.saveOrUpdateBatchResults(entities)).isSameAs(failure);
    }

    @Test
    void reportsNoWritesForEmptyBatches() {
        assertThat(service.saveBatch(null)).isFalse();
        assertThat(service.saveBatch(List.of())).isFalse();
        assertThat(service.updateBatchById(null)).isFalse();
        assertThat(service.updateBatchById(List.of())).isFalse();
        assertThat(service.saveOrUpdateBatch(null)).isFalse();
        assertThat(service.saveOrUpdateBatch(List.of())).isFalse();
        assertThat(service.saveBatchResults(null)).isEmpty();
        assertThat(service.saveBatchResults(List.of(), 2)).isEmpty();
        assertThat(service.updateBatchResultsById(null)).isEmpty();
        assertThat(service.updateBatchResultsById(List.of(), 2)).isEmpty();
        assertThat(service.saveOrUpdateBatchResults(null)).isEmpty();
        assertThat(service.saveOrUpdateBatchResults(List.of(), 2)).isEmpty();
        assertThat(service.deleteByIds(null)).isFalse();
        assertThat(service.deleteByIds(List.of())).isFalse();

        verifyNoInteractions(mapper);
    }

    @Test
    void batchDeleteReportsWhetherAnyRowWasDeleted() {
        var ids = List.of("existing-id", "missing-id");
        when(mapper.deleteByIds(ids)).thenReturn(0, 1);

        assertThat(service.deleteByIds(ids)).isFalse();
        assertThat(service.deleteByIds(ids)).isTrue();
    }

    @Test
    void readsExistenceCountAndListUsingCondition() {
        var condition = Wrappers.<TestEntity>query().eq("id", "existing-id");
        var entity = new TestEntity();
        when(mapper.exists(condition)).thenReturn(true, false);
        when(mapper.selectCount(condition)).thenReturn(1L, 0L);
        when(mapper.selectList(condition)).thenReturn(List.of(entity)).thenReturn(List.of());

        assertThat(service.exists(condition)).isTrue();
        assertThat(service.exists(condition)).isFalse();
        assertThat(service.count(condition)).isEqualTo(1L);
        assertThat(service.count(condition)).isZero();
        assertThat(service.list(condition)).containsExactly(entity);
        assertThat(service.list(condition)).isEmpty();
    }

    @Test
    void readsOptionalEntityWithoutSuppressingMultipleRowErrors() {
        var condition = Wrappers.<TestEntity>query().eq("update_id", "operator-id");
        var entity = new TestEntity();
        var failure = new TooManyResultsException("multiple matching rows");
        when(mapper.selectOne(condition, true)).thenReturn(entity, null).thenThrow(failure);

        assertThat(service.getOneOpt(condition)).contains(entity);
        assertThat(service.getOneOpt(condition)).isEmpty();
        assertThatThrownBy(() -> service.getOneOpt(condition)).isSameAs(failure);
        assertThatThrownBy(() -> service.getOneOpt(condition, true)).isSameAs(failure);
    }

    @Test
    void returnsFirstEntityWhenMultipleRowErrorsAreSuppressed() {
        var condition = Wrappers.<TestEntity>query().orderByAsc("id");
        var first = new TestEntity();
        var second = new TestEntity();
        when(mapper.selectOne(condition, false)).thenCallRealMethod();
        when(mapper.selectList(same(condition), any(RowBounds.class))).thenReturn(List.of(first, second), List.of());

        assertThat(service.getOneOpt(condition, false)).contains(first);
        assertThat(service.getOneOpt(condition, false)).isEmpty();
    }

    @Test
    void pagesUsingRequestedSizeAndReturnsRecordsAndTotal() {
        var query = new PageQuery();
        query.setPage(2);
        query.setPageSize(501);
        var condition = Wrappers.<TestEntity>query().orderByAsc("id");
        var entity = new TestEntity();
        when(mapper.selectPage(any(), same(condition))).thenAnswer(invocation -> {
            Page<TestEntity> page = invocation.getArgument(0);
            assertThat(page.getCurrent()).isEqualTo(2L);
            assertThat(page.getSize()).isEqualTo(501L);
            assertThat(page.searchCount()).isTrue();
            page.setRecords(List.of(entity));
            page.setTotal(520L);
            return page;
        });

        var result = service.listPage(query, condition);

        assertThat(result.getItems()).containsExactly(entity);
        assertThat(result.getTotal()).isEqualTo(520L);
    }

    @Test
    void updatesWithOriginalEntityAndConditionAndReportsWriteResults() {
        var entity = new TestEntity();
        entity.setVersion(4L);
        var condition = Wrappers.<TestEntity>update().eq("id", "existing-id").set("update_id", null);
        var failure = new IllegalStateException("update failed");
        when(mapper.update(entity, condition)).thenReturn(1, 0).thenThrow(failure);
        when(mapper.update(null, condition)).thenReturn(1, 0).thenThrow(failure);

        assertThat(service.update(entity, condition)).isTrue();
        assertThat(service.update(entity, condition)).isFalse();
        assertThatThrownBy(() -> service.update(entity, condition)).isSameAs(failure);
        assertThat(service.update(condition)).isTrue();
        assertThat(service.update(condition)).isFalse();
        assertThatThrownBy(() -> service.update(condition)).isSameAs(failure);
    }

    @Test
    void deletesUsingOriginalConditionAndReportsWriteResults() {
        var condition = Wrappers.<TestEntity>query().eq("id", "existing-id");
        var failure = new IllegalStateException("delete failed");
        when(mapper.delete(condition)).thenReturn(1, 0).thenThrow(failure);

        assertThat(service.delete(condition)).isTrue();
        assertThat(service.delete(condition)).isFalse();
        assertThatThrownBy(() -> service.delete(condition)).isSameAs(failure);
    }

    @Test
    void nativeMybatisPlusDefaultsGenerateConditionalLogicalDeleteAndProtectUnfilteredWrites() {
        var configuration = new MybatisConfiguration();
        configuration.addMapper(TestMapper.class);
        var interceptor = new BlockAttackInnerInterceptor();
        var condition = Wrappers.<TestEntity>query().eq("id", "existing-id");
        String deleteSql = mappedSql(configuration, "delete", condition);

        assertThat(deleteSql).containsPattern("UPDATE crud_service_test\\s+SET deleted\\s*=\\s*1")
                .containsPattern("deleted\\s*=\\s*0")
                .containsPattern("id\\s*=\\s*\\?");
        assertThatCode(() -> interceptor.parserSingle(deleteSql, null)).doesNotThrowAnyException();
        assertThatThrownBy(() -> interceptor.parserSingle(mappedSql(configuration, "delete", Wrappers.query()), null))
                .isInstanceOf(MybatisPlusException.class)
                .hasMessageContaining("Prohibition of table update operation");

        var unfilteredUpdate = Wrappers.<TestEntity>update().set("update_id", "operator-id");
        assertThatThrownBy(() -> interceptor.parserSingle(mappedSql(configuration, "update", unfilteredUpdate), null))
                .isInstanceOf(MybatisPlusException.class)
                .hasMessageContaining("Prohibition of table update operation");
    }

    @Test
    void propagatesMapperFailures() {
        var failure = new IllegalStateException("mapper failed");
        when(mapper.selectById("existing-id")).thenThrow(failure);

        assertThatThrownBy(() -> service.getOptById("existing-id")).isSameAs(failure);
    }

    @Test
    void writesOnlyExplicitFieldsWithMappedIdVersionAndAudit() {
        var configuration = new MybatisConfiguration();
        var globalConfig = GlobalConfigUtils.defaults();
        globalConfig.getDbConfig().setUpdateStrategy(FieldStrategy.ALWAYS);
        GlobalConfigUtils.setGlobalConfig(configuration, globalConfig);
        configuration.addMapper(TestMapper.class);
        var source = new TestEntity();
        source.id = "stored-id";
        source.setVersion(0L);
        source.setUpdateId("previous-operator");
        var crudService = new TestService(mapper);
        ReflectionTestUtils.setField(crudService, "loginUserIdProvider",
                (LoginUserIdProvider) () -> Optional.of("current-operator"));

        when(mapper.update(isNull(), any())).thenAnswer(invocation -> {
            LambdaUpdateWrapper<TestEntity> fields = invocation.getArgument(1);
            String sql = mappedSql(configuration, "update", fields).replaceAll("\\s+", " ");
            assertThat(sql).contains("SET item_name=?,version=version + 1,update_time=?,update_id=?")
                    .contains("deleted=0", "id = ?", "version = ?");
            assertThat(fields.getParamNameValuePairs().values()).contains("stored-id", 0L, null, "current-operator")
                    .anyMatch(LocalDateTime.class::isInstance);
            return 1;
        });

        assertThat(crudService.updateFieldsById(source, fields -> fields.set(TestEntity::getName, null))).isTrue();
        assertThat(source.getVersion()).isEqualTo(1L);
    }

    @Test
    void keepsOldVersionOnConflictAndOmitsUpdateIdWithoutSessionUser() {
        new MybatisConfiguration().addMapper(TestMapper.class);
        var source = new TestEntity();
        source.id = "stored-id";
        source.setVersion(4L);
        source.setUpdateId("previous-operator");
        when(mapper.update(isNull(), any())).thenAnswer(invocation -> {
            LambdaUpdateWrapper<TestEntity> fields = invocation.getArgument(1);
            assertThat(fields.getSqlSet()).doesNotContain("update_id");
            return 0;
        });

        assertThat(new TestService(mapper).updateFieldsById(source, fields -> fields.set(TestEntity::getName, "")))
                .isFalse();
        assertThat(source.getVersion()).isEqualTo(4L);
    }

    @Test
    void missingOldVersionUsesEqualityAndReturnsFalseOnNoMatch() {
        var configuration = new MybatisConfiguration();
        configuration.addMapper(TestMapper.class);
        var source = new TestEntity();
        source.id = "stored-id";
        var crudService = new TestService(mapper);
        when(mapper.update(isNull(), any())).thenAnswer(invocation -> {
            LambdaUpdateWrapper<TestEntity> fields = invocation.getArgument(1);
            String sql = mappedSql(configuration, "update", fields).replaceAll("\\s+", " ");
            assertThat(sql).contains("deleted=0", "id = ?", "version = ?");
            assertThat(fields.getParamNameValuePairs().values()).contains("stored-id", null, "name");
            return 0;
        });

        assertThat(crudService.updateFieldsById(source, fields -> fields.set(TestEntity::getName, "name"))).isFalse();
        assertThat(source.getVersion()).isNull();
        verify(mapper).update(isNull(), any());
    }

    private static String mappedSql(MybatisConfiguration configuration, String method, Wrapper<TestEntity> condition) {
        return configuration.getMappedStatement(TestMapper.class.getName() + "." + method)
                .getBoundSql(Map.of(Constants.WRAPPER, condition))
                .getSql();
    }

    @TableName("crud_service_test")
    private static class TestEntity extends CrudEntity {
        @TableId("id")
        private String id;

        @Getter
        @TableField("item_name")
        private String name;
    }

    private interface TestMapper extends CrudMapper<TestEntity> {
    }

    static class TestService extends CrudService<TestMapper, TestEntity> {

        TestService(TestMapper mapper) {
            this.baseMapper = mapper;
        }

        @Override
        public Class<TestMapper> getMapperClass() {
            return TestMapper.class;
        }

        @Override
        protected SqlSessionFactory getSqlSessionFactory() {
            return mock(SqlSessionFactory.class);
        }
    }
}
