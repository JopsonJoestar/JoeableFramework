package com.joeableframework.ecwms.modules.cost.convert;

import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractCreateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractUpdateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostContractDetail;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostContractOption;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Mapper
public interface CostContractConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "contractNo", source = "contractNo")
    @Mapping(target = "contractName", source = "contractName")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "ieTag", source = "ieTag")
    @Mapping(target = "effectiveStartTime", source = "effectiveStartTime")
    @Mapping(target = "effectiveEndTime", source = "effectiveEndTime")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "shipperId", source = "shipperId")
    @Mapping(target = "costCustomerId", source = "costCustomerId")
    @Mapping(target = "serviceRole", source = "serviceRole")
    @Mapping(target = "settlementDay", source = "settlementDay")
    @Mapping(target = "freeDays", source = "freeDays")
    @Mapping(target = "rentMethod", source = "rentMethod")
    @Mapping(target = "rentStart", source = "rentStart")
    CostContract toEntity(CostContractCreateParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "contractName", source = "contractName")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "ieTag", source = "ieTag")
    @Mapping(target = "effectiveStartTime", source = "effectiveStartTime")
    @Mapping(target = "effectiveEndTime", source = "effectiveEndTime")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "shipperId", source = "shipperId")
    @Mapping(target = "costCustomerId", source = "costCustomerId")
    @Mapping(target = "serviceRole", source = "serviceRole")
    @Mapping(target = "settlementDay", source = "settlementDay")
    @Mapping(target = "freeDays", source = "freeDays")
    @Mapping(target = "rentMethod", source = "rentMethod")
    @Mapping(target = "rentStart", source = "rentStart")
    void toEntity(CostContractUpdateParam param, @MappingTarget CostContract entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "contractNo", source = "contractNo")
    @Mapping(target = "contractName", source = "contractName")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "ieTag", source = "ieTag")
    @Mapping(target = "effectiveStartTime", source = "effectiveStartTime")
    @Mapping(target = "effectiveEndTime", source = "effectiveEndTime")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "shipperId", source = "shipperId")
    @Mapping(target = "costCustomerId", source = "costCustomerId")
    @Mapping(target = "serviceRole", source = "serviceRole")
    @Mapping(target = "settlementDay", source = "settlementDay")
    @Mapping(target = "freeDays", source = "freeDays")
    @Mapping(target = "rentMethod", source = "rentMethod")
    @Mapping(target = "rentStart", source = "rentStart")
    @Mapping(target = "revisionNo", source = "revisionNo")
    @Mapping(target = "costContractId", source = "costContractId")
    @Mapping(target = "auditId", source = "auditId")
    @Mapping(target = "auditTime", source = "auditTime")
    @Mapping(target = "version", source = "version")
    @Mapping(target = "createTime", source = "createTime")
    @Mapping(target = "createId", source = "createId")
    @Mapping(target = "updateTime", source = "updateTime")
    @Mapping(target = "updateId", source = "updateId")
    CostContractDetail toDetail(CostContract entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "costContractId", source = "costContractId")
    @Mapping(target = "contractNo", source = "contractNo")
    @Mapping(target = "contractName", source = "contractName")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "costCustomerId", source = "costCustomerId")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "ieTag", source = "ieTag")
    @Mapping(target = "revisionNo", source = "revisionNo")
    @Mapping(target = "effectiveStartTime", source = "effectiveStartTime")
    @Mapping(target = "effectiveEndTime", source = "effectiveEndTime")
    CostContractOption toOption(CostContract entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "contractNo", source = "contractNo")
    @Mapping(target = "contractName", source = "contractName")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "ieTag", source = "ieTag")
    @Mapping(target = "effectiveStartTime", source = "effectiveStartTime")
    @Mapping(target = "effectiveEndTime", source = "effectiveEndTime")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "shipperId", source = "shipperId")
    @Mapping(target = "costCustomerId", source = "costCustomerId")
    @Mapping(target = "serviceRole", source = "serviceRole")
    @Mapping(target = "settlementDay", source = "settlementDay")
    @Mapping(target = "freeDays", source = "freeDays")
    @Mapping(target = "rentMethod", source = "rentMethod")
    @Mapping(target = "rentStart", source = "rentStart")
    @Mapping(target = "sysOrgCode", source = "sysOrgCode")
    CostContract toRevision(CostContract source);

    default LocalDateTime midnight(LocalDate date) {
        return date == null ? null : date.atStartOfDay();
    }

    default LocalDate day(LocalDateTime midnight) {
        return midnight == null ? null : midnight.toLocalDate();
    }
}
