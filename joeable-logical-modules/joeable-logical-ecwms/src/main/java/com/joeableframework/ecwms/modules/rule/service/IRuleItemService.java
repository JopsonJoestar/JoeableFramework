package com.joeableframework.ecwms.modules.rule.service;

import com.joeableframework.mybatisplus.entity.CrudEntity;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface IRuleItemService<T extends CrudEntity> extends ICrudService<T> {
    List<T> listByRuleId(String ruleId);

    void deleteByRuleId(String ruleId);
}
