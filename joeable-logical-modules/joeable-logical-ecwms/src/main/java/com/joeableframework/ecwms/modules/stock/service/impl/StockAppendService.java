package com.joeableframework.ecwms.modules.stock.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.joeableframework.ecwms.modules.stock.service.IStockAppendService;
import com.joeableframework.mybatisplus.entity.BaseEntity;
import com.joeableframework.mybatisplus.mapper.BaseMapper;
import com.joeableframework.mybatisplus.service.BaseService;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public abstract class StockAppendService<M extends BaseMapper<T>, T extends BaseEntity>
        extends BaseService<M, T> implements IStockAppendService<T> {

    @Override
    public boolean save(T entity) {
        return super.save(entity);
    }

    @Override
    public Optional<T> getOptById(Serializable id) {
        return super.getOptById(id);
    }

    @Override
    public Optional<T> getOneOpt(Wrapper<T> condition) {
        return super.getOneOpt(condition);
    }

    @Override
    public List<T> listByIds(Collection<? extends Serializable> ids) {
        return ids.isEmpty() ? List.of() : super.listByIds(ids);
    }

    @Override
    public List<T> list(Wrapper<T> condition) {
        return super.list(condition);
    }

    @Override
    public boolean exists(Wrapper<T> condition) {
        return super.exists(condition);
    }
}
