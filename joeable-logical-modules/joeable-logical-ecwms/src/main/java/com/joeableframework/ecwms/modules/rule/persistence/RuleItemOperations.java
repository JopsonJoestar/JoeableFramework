package com.joeableframework.ecwms.modules.rule.persistence;

import com.joeableframework.mybatisplus.entity.CrudEntity;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface RuleItemOperations<T extends CrudEntity> extends ICrudService<T> {
    List<T> listByRuleId(String ruleId);

    void deleteByRuleId(String ruleId);
}
