package com.joeableframework.ecwms.modules.rule.convert;

import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleStepParam;

import java.util.Map;

public interface RuleItemConvert<T> {
    T toEntity(RuleStepParam param, String ruleId, String json);

    RuleStepParam toStep(T entity, Map<String, Object> params);
}
