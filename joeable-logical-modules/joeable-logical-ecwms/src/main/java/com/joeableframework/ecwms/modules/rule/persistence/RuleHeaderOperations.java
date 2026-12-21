package com.joeableframework.ecwms.modules.rule.persistence;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RulePageQuery;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface RuleHeaderOperations<T extends CrudEntity> extends ICrudService<T> {
    PageResult<T> listPage(RulePageQuery query);

    List<T> listEnabled(String warehouseId);

    boolean updateEnabledById(T entity, Boolean enabled);

    boolean deleteByIdAndVersion(T entity);
}
