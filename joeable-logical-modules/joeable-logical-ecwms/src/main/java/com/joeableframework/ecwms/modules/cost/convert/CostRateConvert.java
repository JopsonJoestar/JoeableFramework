package com.joeableframework.ecwms.modules.cost.convert;

import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateCreateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateUpdateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostRateDetail;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostRateOption;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRate;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Mapper
public interface CostRateConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "rateNo", source = "rateNo")
    @Mapping(target = "rateName", source = "rateName")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "ieTag", source = "ieTag")
    @Mapping(target = "effectiveStartTime", source = "effectiveStartTime")
    @Mapping(target = "effectiveEndTime", source = "effectiveEndTime")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "costRateCode", source = "costRateCode")
    @Mapping(target = "costMode", source = "costMode")
    @Mapping(target = "costBasis", source = "costBasis")
    @Mapping(target = "costUnit", source = "costUnit")
    @Mapping(target = "chargeScope", source = "chargeScope")
    @Mapping(target = "formulaCode", source = "formulaCode")
    @Mapping(target = "price", source = "price")
    @Mapping(target = "minimumAmount", source = "minimumAmount")
    @Mapping(target = "minimumCycle", source = "minimumCycle")
    @Mapping(target = "skuCostType", source = "skuCostType")
    @Mapping(target = "bonded", source = "bonded")
    @Mapping(target = "jobMode", source = "jobMode")
    CostRate toEntity(CostRateCreateParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "rateName", source = "rateName")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "ieTag", source = "ieTag")
    @Mapping(target = "effectiveStartTime", source = "effectiveStartTime")
    @Mapping(target = "effectiveEndTime", source = "effectiveEndTime")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "costRateCode", source = "costRateCode")
    @Mapping(target = "costMode", source = "costMode")
    @Mapping(target = "costBasis", source = "costBasis")
    @Mapping(target = "costUnit", source = "costUnit")
    @Mapping(target = "chargeScope", source = "chargeScope")
    @Mapping(target = "formulaCode", source = "formulaCode")
    @Mapping(target = "price", source = "price")
    @Mapping(target = "minimumAmount", source = "minimumAmount")
    @Mapping(target = "minimumCycle", source = "minimumCycle")
    @Mapping(target = "skuCostType", source = "skuCostType")
    @Mapping(target = "bonded", source = "bonded")
    @Mapping(target = "jobMode", source = "jobMode")
    void toEntity(CostRateUpdateParam param, @MappingTarget CostRate entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "rateNo", source = "rateNo")
    @Mapping(target = "rateName", source = "rateName")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "ieTag", source = "ieTag")
    @Mapping(target = "effectiveStartTime", source = "effectiveStartTime")
    @Mapping(target = "effectiveEndTime", source = "effectiveEndTime")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "costRateCode", source = "costRateCode")
    @Mapping(target = "costMode", source = "costMode")
    @Mapping(target = "costBasis", source = "costBasis")
    @Mapping(target = "costUnit", source = "costUnit")
    @Mapping(target = "chargeScope", source = "chargeScope")
    @Mapping(target = "formulaCode", source = "formulaCode")
    @Mapping(target = "price", source = "price")
    @Mapping(target = "minimumAmount", source = "minimumAmount")
    @Mapping(target = "minimumCycle", source = "minimumCycle")
    @Mapping(target = "skuCostType", source = "skuCostType")
    @Mapping(target = "bonded", source = "bonded")
    @Mapping(target = "jobMode", source = "jobMode")
    @Mapping(target = "costRateId", source = "costRateId")
    @Mapping(target = "auditId", source = "auditId")
    @Mapping(target = "auditTime", source = "auditTime")
    @Mapping(target = "version", source = "version")
    @Mapping(target = "createTime", source = "createTime")
    @Mapping(target = "createId", source = "createId")
    @Mapping(target = "updateTime", source = "updateTime")
    @Mapping(target = "updateId", source = "updateId")
    CostRateDetail toDetail(CostRate entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "costRateId", source = "costRateId")
    @Mapping(target = "rateNo", source = "rateNo")
    @Mapping(target = "rateName", source = "rateName")
    @Mapping(target = "effectiveStartTime", source = "effectiveStartTime")
    @Mapping(target = "effectiveEndTime", source = "effectiveEndTime")
    @Mapping(target = "costRateCode", source = "costRateCode")
    @Mapping(target = "costBasis", source = "costBasis")
    CostRateOption toOption(CostRate entity);

    default LocalDateTime midnight(LocalDate date) {
        return date == null ? null : date.atStartOfDay();
    }

    default LocalDate day(LocalDateTime midnight) {
        return midnight == null ? null : midnight.toLocalDate();
    }
}
