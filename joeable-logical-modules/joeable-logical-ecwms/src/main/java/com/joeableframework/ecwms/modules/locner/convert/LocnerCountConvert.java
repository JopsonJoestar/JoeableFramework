package com.joeableframework.ecwms.modules.locner.convert;

import com.joeableframework.ecwms.modules.locner.domain.dto.param.LocnerCountCreateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.LocnerCountUpdateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.LocnerCountDetail;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCount;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface LocnerCountConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locnerCountStatus", constant = "DRAFT")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "locnerCountType", source = "locnerCountType")
    @Mapping(target = "locnerCountMethod", source = "locnerCountMethod")
    @Mapping(target = "freezeScope", source = "freezeScope")
    @Mapping(target = "wareZoneId", source = "wareZoneId")
    @Mapping(target = "wareBinId", source = "wareBinId")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "shipperId", source = "shipperId")
    @Mapping(target = "supplierId", source = "supplierId")
    @Mapping(target = "skuId", source = "skuId")
    @Mapping(target = "palletNo", source = "palletNo")
    @Mapping(target = "batchNo", source = "batchNo")
    @Mapping(target = "qcStatus", source = "qcStatus")
    @Mapping(target = "putStartTime", source = "putStartTime")
    @Mapping(target = "putEndTime", source = "putEndTime")
    @Mapping(target = "eventStartTime", source = "eventStartTime")
    @Mapping(target = "eventEndTime", source = "eventEndTime")
    @Mapping(target = "remark", source = "remark")
    LocnerCount toEntity(LocnerCountCreateParam param);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "locnerCountType", source = "locnerCountType")
    @Mapping(target = "locnerCountMethod", source = "locnerCountMethod")
    @Mapping(target = "freezeScope", source = "freezeScope")
    @Mapping(target = "wareZoneId", source = "wareZoneId")
    @Mapping(target = "wareBinId", source = "wareBinId")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "shipperId", source = "shipperId")
    @Mapping(target = "supplierId", source = "supplierId")
    @Mapping(target = "skuId", source = "skuId")
    @Mapping(target = "palletNo", source = "palletNo")
    @Mapping(target = "batchNo", source = "batchNo")
    @Mapping(target = "qcStatus", source = "qcStatus")
    @Mapping(target = "putStartTime", source = "putStartTime")
    @Mapping(target = "putEndTime", source = "putEndTime")
    @Mapping(target = "eventStartTime", source = "eventStartTime")
    @Mapping(target = "eventEndTime", source = "eventEndTime")
    @Mapping(target = "remark", source = "remark")
    void toEntity(LocnerCountUpdateParam param, @MappingTarget LocnerCount entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "locnerCountMethod", source = "locnerCountMethod")
    @Mapping(target = "freezeScope", source = "freezeScope")
    @Mapping(target = "wareZoneId", source = "wareZoneId")
    @Mapping(target = "wareBinId", source = "wareBinId")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "shipperId", source = "shipperId")
    @Mapping(target = "supplierId", source = "supplierId")
    @Mapping(target = "skuId", source = "skuId")
    @Mapping(target = "palletNo", source = "palletNo")
    @Mapping(target = "batchNo", source = "batchNo")
    @Mapping(target = "qcStatus", source = "qcStatus")
    @Mapping(target = "putStartTime", source = "putStartTime")
    @Mapping(target = "putEndTime", source = "putEndTime")
    @Mapping(target = "eventStartTime", source = "eventStartTime")
    @Mapping(target = "eventEndTime", source = "eventEndTime")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "sysOrgCode", source = "sysOrgCode")
    @Mapping(target = "counterId", source = "counterId")
    @Mapping(target = "plannedTime", source = "plannedTime")
    @Mapping(target = "locnerCountType", constant = "RECOUNT")
    @Mapping(target = "locnerCountStatus", constant = "COUNTED")
    @Mapping(target = "parentCountId", source = "locnerCountId")
    LocnerCount toArchive(LocnerCount source);

    LocnerCountDetail toDetail(LocnerCount source);
}
