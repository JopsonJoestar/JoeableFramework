package com.joeableframework.ecwms.modules.rule.convert;

import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleCreateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleRow;
import com.joeableframework.ecwms.modules.rule.domain.entity.WaveRule;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper
public interface WaveRuleConvert extends RuleConvert<WaveRule> {

    @Override
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "ruleName", source = "param.ruleName")
    @Mapping(target = "warehouseId", source = "param.warehouseId")
    @Mapping(target = "sysOrgCode", source = "sysOrgCode")
    @Mapping(target = "entrusterId", source = "param.entrusterId")
    @Mapping(target = "carrierId", source = "param.carrierId")
    @Mapping(target = "cronExpression", source = "param.cronExpression")
    @Mapping(target = "maxOrderCount", source = "param.maxOrderCount")
    @Mapping(target = "rulePriority", source = "param.rulePriority")
    @Mapping(target = "enabled", constant = "false")
    @Mapping(target = "remark", source = "param.remark")
    WaveRule toEntity(RuleCreateParam param, String sysOrgCode);

    @Override
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "ruleName", source = "ruleName")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "carrierId", source = "carrierId")
    @Mapping(target = "cronExpression", source = "cronExpression")
    @Mapping(target = "maxOrderCount", source = "maxOrderCount")
    @Mapping(target = "rulePriority", source = "rulePriority")
    @Mapping(target = "remark", source = "remark")
    void toEntity(RuleCreateParam param, @MappingTarget WaveRule entity);

    @Override
    @Mapping(target = "items", ignore = true)
    @Mapping(target = "createName", ignore = true)
    @Mapping(target = "updateName", ignore = true)
    @Mapping(target = "warehouseName", ignore = true)
    @Mapping(target = "entrusterName", ignore = true)
    @Mapping(target = "skuName", ignore = true)
    @Mapping(target = "carrierName", ignore = true)
    @Mapping(target = "skuId", ignore = true)
    RuleRow toRow(WaveRule entity);
}
