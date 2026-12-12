package com.joeableframework.mybatisplus.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Assert;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.toolkit.SqlHelper;
import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.security.LoginUserIdProvider;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.executor.BatchResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public abstract class CrudService<M extends CrudMapper<T>, T extends CrudEntity>
        extends BaseService<M, T> implements ICrudService<T> {

    @Autowired(required = false)
    private LoginUserIdProvider loginUserIdProvider;

    @Override
    public Optional<T> getOptById(Serializable id) {
        return super.getOptById(id);
    }

    @Override
    public Optional<T> getOneOpt(Wrapper<T> condition) {
        return super.getOneOpt(condition);
    }

    @Override
    public Optional<T> getOneOpt(Wrapper<T> condition, boolean throwEx) {
        return super.getOneOpt(condition, throwEx);
    }

    @Override
    public boolean exists(Wrapper<T> condition) {
        return super.exists(condition);
    }

    @Override
    public long count(Wrapper<T> condition) {
        return super.count(condition);
    }

    @Override
    public List<T> listByIds(Collection<? extends Serializable> ids) {
        return CollUtil.isEmpty(ids) ? List.of() : super.listByIds(ids);
    }

    @Override
    public List<T> list(Wrapper<T> condition) {
        return super.list(condition);
    }

    @Override
    public PageResult<T> listPage(PageQuery query, Wrapper<T> condition) {
        Page<T> result = super.page(Page.of(query.getPage(), query.getPageSize()), condition);
        return new PageResult<>(result.getRecords(), result.getTotal());
    }

    @Override
    public boolean save(T entity) {
        return super.save(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveBatch(Collection<T> entities) {
        if (CollUtil.isEmpty(entities)) {
            return false;
        }
        return saveBatch(entities, DEFAULT_BATCH_SIZE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveBatch(Collection<T> entities, int batchSize) {
        return super.saveBatch(entities, batchSize);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<BatchResult> saveBatchResults(Collection<T> entities) {
        return saveBatchResults(entities, DEFAULT_BATCH_SIZE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<BatchResult> saveBatchResults(Collection<T> entities, int batchSize) {
        return CollUtil.isEmpty(entities) ? List.of() : getBaseMapper().insert(entities, batchSize);
    }

    @Override
    public boolean saveOrUpdate(T entity) {
        return super.saveOrUpdate(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveOrUpdateBatch(Collection<T> entities) {
        if (CollUtil.isEmpty(entities)) {
            return false;
        }
        return saveOrUpdateBatch(entities, DEFAULT_BATCH_SIZE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveOrUpdateBatch(Collection<T> entities, int batchSize) {
        return super.saveOrUpdateBatch(entities, batchSize);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<BatchResult> saveOrUpdateBatchResults(Collection<T> entities) {
        return saveOrUpdateBatchResults(entities, DEFAULT_BATCH_SIZE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<BatchResult> saveOrUpdateBatchResults(Collection<T> entities, int batchSize) {
        return CollUtil.isEmpty(entities) ? List.of() : getBaseMapper().insertOrUpdate(entities, batchSize);
    }

    @Override
    public boolean updateById(T entity) {
        return super.updateById(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateBatchById(Collection<T> entities) {
        if (CollUtil.isEmpty(entities)) {
            return false;
        }
        return updateBatchById(entities, DEFAULT_BATCH_SIZE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateBatchById(Collection<T> entities, int batchSize) {
        return super.updateBatchById(entities, batchSize);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<BatchResult> updateBatchResultsById(Collection<T> entities) {
        return updateBatchResultsById(entities, DEFAULT_BATCH_SIZE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<BatchResult> updateBatchResultsById(Collection<T> entities, int batchSize) {
        return CollUtil.isEmpty(entities) ? List.of() : getBaseMapper().updateById(entities, batchSize);
    }

    @Override
    public boolean update(T entity, Wrapper<T> condition) {
        return super.update(entity, condition);
    }

    @Override
    public boolean update(Wrapper<T> condition) {
        return super.update(condition);
    }

    @Override
    public boolean deleteById(Serializable id) {
        return super.removeById(id);
    }

    @Override
    public boolean deleteByIds(Collection<? extends Serializable> ids) {
        return super.removeByIds(ids);
    }

    @Override
    public boolean delete(Wrapper<T> condition) {
        return super.remove(condition);
    }

    protected boolean updateFieldsById(T source, Consumer<LambdaUpdateWrapper<T>> writeFields) {
        Long oldVersion = source.getVersion();
        TableInfo tableInfo = SqlHelper.table(source.getClass());
        Assert.isTrue(tableInfo.havePK(), "实体缺少主键映射");
        Object id = Assert.notNull(tableInfo.getPropertyValue(source, tableInfo.getKeyProperty()), "实体主键不能为空");

        @SuppressWarnings("unchecked")
        Class<T> entityType = (Class<T>) tableInfo.getEntityType();
        UpdateWrapper<T> update = Wrappers.<T>update().setEntityClass(entityType);
        LambdaUpdateWrapper<T> fields = update.lambda();
        writeFields.accept(fields);
        Assert.isTrue(fields.getEntity() == null && fields.getSqlSegment().isEmpty(), "局部更新只允许设置待写字段");
        Assert.notBlank(fields.getSqlSet(), "局部更新至少指定一个待写字段");

        update.eq(tableInfo.getKeyColumn(), id);
        fields.eq(CrudEntity::getVersion, oldVersion)
                .setIncrBy(CrudEntity::getVersion, 1)
                .set(CrudEntity::getUpdateTime, LocalDateTime.now());
        if (loginUserIdProvider != null) {
            loginUserIdProvider.getLoginUserId().ifPresent(userId -> fields.set(CrudEntity::getUpdateId, userId));
        }

        boolean updated = update(fields);
        if (updated) {
            source.setVersion(oldVersion + 1);
        }
        return updated;
    }
}
