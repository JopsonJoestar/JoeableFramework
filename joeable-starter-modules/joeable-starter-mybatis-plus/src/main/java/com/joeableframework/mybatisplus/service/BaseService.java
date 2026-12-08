package com.joeableframework.mybatisplus.service;

import com.baomidou.mybatisplus.spring.repository.CrudRepository;
import com.joeableframework.mybatisplus.entity.BaseEntity;
import com.joeableframework.mybatisplus.mapper.BaseMapper;

public abstract class BaseService<M extends BaseMapper<T>, T extends BaseEntity> extends CrudRepository<M, T> {
}
