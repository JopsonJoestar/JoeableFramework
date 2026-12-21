package com.joeableframework.mybatisplus.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.spring.repository.CrudRepository;
import com.joeableframework.mybatisplus.entity.BaseEntity;
import com.joeableframework.mybatisplus.mapper.BaseMapper;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** 集中实现仓储默认方法，供表级接口按需声明新增和查询操作。 */
public abstract class BaseService<M extends BaseMapper<T>, T extends BaseEntity> extends CrudRepository<M, T> {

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
