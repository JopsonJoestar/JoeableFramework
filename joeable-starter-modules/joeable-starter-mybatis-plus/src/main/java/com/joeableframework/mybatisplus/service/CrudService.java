package com.joeableframework.mybatisplus.service;

import com.joeableframework.mybatisplus.entity.CrudEntity;
import com.joeableframework.mybatisplus.mapper.CrudMapper;

public abstract class CrudService<M extends CrudMapper<T>, T extends CrudEntity> extends BaseService<M, T> {
}
