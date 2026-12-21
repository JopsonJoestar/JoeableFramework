package com.joeableframework.ecwms.common.persistence;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.joeableframework.mybatisplus.entity.BaseEntity;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** 库存来源、库存流水和计费快照仅允许追加和查询。 */
public interface AppendOnlyOperations<T extends BaseEntity> {

    boolean save(T entity);

    Optional<T> getOptById(Serializable id);

    Optional<T> getOneOpt(Wrapper<T> condition);

    List<T> listByIds(Collection<? extends Serializable> ids);

    List<T> list(Wrapper<T> condition);

    boolean exists(Wrapper<T> condition);
}
