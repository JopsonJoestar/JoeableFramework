package com.joeableframework.ecwms.modules.rule.convert;

import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleStepParam;
import com.joeableframework.ecwms.modules.rule.domain.entity.PickRuleItem;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Map;

@Mapper
public interface PickRuleItemConvert extends RuleItemConvert<PickRuleItem> {

    @Override
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "ruleId", source = "ruleId")
    @Mapping(target = "ruleCode", source = "param.ruleCode")
    @Mapping(target = "ruleParams", source = "json")
    @Mapping(target = "ruleOrder", source = "param.ruleOrder")
    @Mapping(target = "measureDimension", source = "param.measureDimension")
    @Mapping(target = "missingExpiryPolicy", source = "param.missingExpiryPolicy")
    @Mapping(target = "enabled", source = "param.enabled")
    @Mapping(target = "remark", source = "param.remark")
    PickRuleItem toEntity(RuleStepParam param, String ruleId, String json);

    @Override
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "ruleCode", source = "entity.ruleCode")
    @Mapping(target = "ruleParams", source = "params")
    @Mapping(target = "ruleOrder", source = "entity.ruleOrder")
    @Mapping(target = "measureDimension", source = "entity.measureDimension")
    @Mapping(target = "missingExpiryPolicy", source = "entity.missingExpiryPolicy")
    @Mapping(target = "enabled", source = "entity.enabled")
    @Mapping(target = "remark", source = "entity.remark")
    RuleStepParam toStep(PickRuleItem entity, Map<String, Object> params);
}
