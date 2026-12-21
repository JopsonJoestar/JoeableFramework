package com.joeableframework.ecwms.modules.rule.convert;

import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleCreateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleRow;
import com.joeableframework.ecwms.modules.rule.domain.entity.PickRule;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper
public interface PickRuleConvert extends RuleConvert<PickRule> {

    @Override
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "ruleName", source = "param.ruleName")
    @Mapping(target = "warehouseId", source = "param.warehouseId")
    @Mapping(target = "sysOrgCode", source = "sysOrgCode")
    @Mapping(target = "entrusterId", source = "param.entrusterId")
    @Mapping(target = "skuId", source = "param.skuId")
    @Mapping(target = "rulePriority", source = "param.rulePriority")
    @Mapping(target = "enabled", constant = "false")
    @Mapping(target = "remark", source = "param.remark")
    PickRule toEntity(RuleCreateParam param, String sysOrgCode);

    @Override
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "ruleName", source = "ruleName")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "skuId", source = "skuId")
    @Mapping(target = "rulePriority", source = "rulePriority")
    @Mapping(target = "remark", source = "remark")
    void toEntity(RuleCreateParam param, @MappingTarget PickRule entity);

    @Override
    @Mapping(target = "items", ignore = true)
    @Mapping(target = "createName", ignore = true)
    @Mapping(target = "updateName", ignore = true)
    @Mapping(target = "warehouseName", ignore = true)
    @Mapping(target = "entrusterName", ignore = true)
    @Mapping(target = "skuName", ignore = true)
    @Mapping(target = "carrierName", ignore = true)
    @Mapping(target = "carrierId", ignore = true)
    @Mapping(target = "maxOrderCount", ignore = true)
    @Mapping(target = "cronExpression", ignore = true)
    RuleRow toRow(PickRule entity);
}
