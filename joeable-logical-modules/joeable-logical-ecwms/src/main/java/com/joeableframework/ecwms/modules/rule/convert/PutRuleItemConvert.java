package com.joeableframework.ecwms.modules.rule.convert;

import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleStepParam;
import com.joeableframework.ecwms.modules.rule.domain.entity.PutRuleItem;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Map;

@Mapper
public interface PutRuleItemConvert extends RuleItemConvert<PutRuleItem> {

    @Override
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "ruleId", source = "ruleId")
    @Mapping(target = "ruleCode", source = "param.ruleCode")
    @Mapping(target = "ruleParams", source = "json")
    @Mapping(target = "ruleOrder", source = "param.ruleOrder")
    @Mapping(target = "enabled", source = "param.enabled")
    @Mapping(target = "remark", source = "param.remark")
    PutRuleItem toEntity(RuleStepParam param, String ruleId, String json);

    @Override
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "ruleCode", source = "entity.ruleCode")
    @Mapping(target = "ruleParams", source = "params")
    @Mapping(target = "ruleOrder", source = "entity.ruleOrder")
    @Mapping(target = "enabled", source = "entity.enabled")
    @Mapping(target = "remark", source = "entity.remark")
    RuleStepParam toStep(PutRuleItem entity, Map<String, Object> params);
}
