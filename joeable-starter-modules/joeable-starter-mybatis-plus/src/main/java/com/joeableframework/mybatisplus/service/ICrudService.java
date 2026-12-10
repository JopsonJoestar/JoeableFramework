package com.joeableframework.mybatisplus.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import org.apache.ibatis.executor.BatchResult;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ICrudService<T extends CrudEntity> {

    Optional<T> getOptById(Serializable id);

    Optional<T> getOneOpt(Wrapper<T> condition);

    Optional<T> getOneOpt(Wrapper<T> condition, boolean throwEx);

    boolean exists(Wrapper<T> condition);

    long count(Wrapper<T> condition);

    List<T> listByIds(Collection<? extends Serializable> ids);

    List<T> list(Wrapper<T> condition);

    PageResult<T> listPage(PageQuery query, Wrapper<T> condition);

    boolean save(T entity);

    boolean saveBatch(Collection<T> entities);

    boolean saveBatch(Collection<T> entities, int batchSize);

    List<BatchResult> saveBatchResults(Collection<T> entities);

    List<BatchResult> saveBatchResults(Collection<T> entities, int batchSize);

    boolean saveOrUpdate(T entity);

    boolean saveOrUpdateBatch(Collection<T> entities);

    boolean saveOrUpdateBatch(Collection<T> entities, int batchSize);

    List<BatchResult> saveOrUpdateBatchResults(Collection<T> entities);

    List<BatchResult> saveOrUpdateBatchResults(Collection<T> entities, int batchSize);

    boolean updateById(T entity);

    boolean updateBatchById(Collection<T> entities);

    boolean updateBatchById(Collection<T> entities, int batchSize);

    List<BatchResult> updateBatchResultsById(Collection<T> entities);

    List<BatchResult> updateBatchResultsById(Collection<T> entities, int batchSize);

    boolean update(T entity, Wrapper<T> condition);

    boolean update(Wrapper<T> condition);

    boolean deleteById(Serializable id);

    boolean deleteByIds(Collection<? extends Serializable> ids);

    boolean delete(Wrapper<T> condition);
}
