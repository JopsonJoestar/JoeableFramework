package com.joeableframework.ecwms.modules.rule.convert;

import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleStepParam;
import com.joeableframework.ecwms.modules.rule.domain.entity.WaveRuleItem;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Map;

@Mapper
public interface WaveRuleItemConvert extends RuleItemConvert<WaveRuleItem> {

    @Override
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "ruleId", source = "ruleId")
    @Mapping(target = "ruleCode", source = "param.ruleCode")
    @Mapping(target = "ruleParams", source = "json")
    @Mapping(target = "ruleOrder", source = "param.ruleOrder")
    @Mapping(target = "enabled", source = "param.enabled")
    @Mapping(target = "remark", source = "param.remark")
    WaveRuleItem toEntity(RuleStepParam param, String ruleId, String json);

    @Override
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "ruleCode", source = "entity.ruleCode")
    @Mapping(target = "ruleParams", source = "params")
    @Mapping(target = "ruleOrder", source = "entity.ruleOrder")
    @Mapping(target = "enabled", source = "entity.enabled")
    @Mapping(target = "remark", source = "entity.remark")
    RuleStepParam toStep(WaveRuleItem entity, Map<String, Object> params);
}
