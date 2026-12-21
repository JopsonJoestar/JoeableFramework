package com.joeableframework.ecwms.modules.cost.convert;

import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractRateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostContractRateRow;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContractRate;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface CostContractRateConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "costRateId", source = "costRateId")
    @Mapping(target = "ratePriority", source = "ratePriority")
    @Mapping(target = "skuCostType", source = "skuCostType")
    @Mapping(target = "bonded", source = "bonded")
    @Mapping(target = "jobMode", source = "jobMode")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    CostContractRate toEntity(CostContractRateParam param);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "costRateId", source = "costRateId")
    @Mapping(target = "ratePriority", source = "ratePriority")
    @Mapping(target = "skuCostType", source = "skuCostType")
    @Mapping(target = "bonded", source = "bonded")
    @Mapping(target = "jobMode", source = "jobMode")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    CostContractRateRow toRow(CostContractRate entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "costRateId", source = "costRateId")
    @Mapping(target = "ratePriority", source = "ratePriority")
    @Mapping(target = "skuCostType", source = "skuCostType")
    @Mapping(target = "bonded", source = "bonded")
    @Mapping(target = "jobMode", source = "jobMode")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    CostContractRate toRevision(CostContractRate source);
}
