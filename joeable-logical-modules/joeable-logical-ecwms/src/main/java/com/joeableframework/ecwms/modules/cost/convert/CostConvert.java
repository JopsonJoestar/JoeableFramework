package com.joeableframework.ecwms.modules.cost.convert;

import com.joeableframework.ecwms.modules.cost.domain.dto.result.CalculatePreview;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CalculateResult;
import com.joeableframework.ecwms.modules.cost.domain.entity.Cost;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface CostConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "costContractId", source = "costContractId")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "sysOrgCode", source = "sysOrgCode")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "costCustomerId", source = "costCustomerId")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "ieTag", source = "ieTag")
    @Mapping(target = "costStatus", constant = "DRAFT")
    @Mapping(target = "costType", constant = "NORMAL")
    Cost toEntity(CostContract contract);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "costContractId", source = "costContractId")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "sysOrgCode", source = "sysOrgCode")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "costCustomerId", source = "costCustomerId")
    @Mapping(target = "costCustomerName", source = "costCustomerName")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "decimalPlaces", source = "decimalPlaces")
    @Mapping(target = "costStartTime", source = "costStartTime")
    @Mapping(target = "costEndTime", source = "costEndTime")
    @Mapping(target = "ieTag", source = "ieTag")
    @Mapping(target = "originalCostId", source = "costId")
    @Mapping(target = "costStatus", constant = "DRAFT")
    @Mapping(target = "costType", constant = "ADJUSTMENT")
    Cost toAdjustment(Cost original);

    CalculatePreview toPreview(CostContract contract);

    CalculateResult toResult(Cost bill);
}
