package com.joeableframework.ecwms.modules.locin.convert;

import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderCreateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderUpdateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinOrderDetail;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrder;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface LocinOrderConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "customerOrderNo", source = "customerOrderNo")
    @Mapping(target = "locinType", source = "locinType")
    @Mapping(target = "arrivingTime", source = "arrivingTime")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "bonded", source = "bonded")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "supplierId", source = "supplierId")
    @Mapping(target = "supplierContactName", source = "supplierContactName")
    @Mapping(target = "supplierContactPhone", source = "supplierContactPhone")
    @Mapping(target = "billNo", source = "billNo")
    @Mapping(target = "containerNo", source = "containerNo")
    @Mapping(target = "sealNo", source = "sealNo")
    @Mapping(target = "voyageNo", source = "voyageNo")
    @Mapping(target = "palletQty", source = "palletQty")
    @Mapping(target = "vehicleNo", source = "vehicleNo")
    @Mapping(target = "vehicleType", source = "vehicleType")
    @Mapping(target = "returnReason", source = "returnReason")
    @Mapping(target = "remark", source = "remark")
    LocinOrder toEntity(LocinOrderCreateParam param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "customerOrderNo", source = "customerOrderNo")
    @Mapping(target = "locinType", source = "locinType")
    @Mapping(target = "arrivingTime", source = "arrivingTime")
    @Mapping(target = "bonded", source = "bonded")
    @Mapping(target = "supplierId", source = "supplierId")
    @Mapping(target = "supplierContactName", source = "supplierContactName")
    @Mapping(target = "supplierContactPhone", source = "supplierContactPhone")
    @Mapping(target = "billNo", source = "billNo")
    @Mapping(target = "containerNo", source = "containerNo")
    @Mapping(target = "sealNo", source = "sealNo")
    @Mapping(target = "voyageNo", source = "voyageNo")
    @Mapping(target = "palletQty", source = "palletQty")
    @Mapping(target = "vehicleNo", source = "vehicleNo")
    @Mapping(target = "vehicleType", source = "vehicleType")
    @Mapping(target = "returnReason", source = "returnReason")
    @Mapping(target = "remark", source = "remark")
    void toEntity(LocinOrderUpdateParam param, @MappingTarget LocinOrder entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locinOrderId", source = "locinOrderId")
    @Mapping(target = "locinOrderNo", source = "locinOrderNo")
    @Mapping(target = "customerOrderNo", source = "customerOrderNo")
    @Mapping(target = "locinType", source = "locinType")
    @Mapping(target = "locinStatus", source = "locinStatus")
    @Mapping(target = "arrivingTime", source = "arrivingTime")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "bonded", source = "bonded")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "supplierId", source = "supplierId")
    @Mapping(target = "supplierContactName", source = "supplierContactName")
    @Mapping(target = "supplierContactPhone", source = "supplierContactPhone")
    @Mapping(target = "billNo", source = "billNo")
    @Mapping(target = "containerNo", source = "containerNo")
    @Mapping(target = "sealNo", source = "sealNo")
    @Mapping(target = "voyageNo", source = "voyageNo")
    @Mapping(target = "palletQty", source = "palletQty")
    @Mapping(target = "vehicleNo", source = "vehicleNo")
    @Mapping(target = "vehicleType", source = "vehicleType")
    @Mapping(target = "returnLocoutOrderId", source = "returnLocoutOrderId")
    @Mapping(target = "returnReason", source = "returnReason")
    @Mapping(target = "auditId", source = "auditId")
    @Mapping(target = "auditTime", source = "auditTime")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "version", source = "version")
    @Mapping(target = "createId", source = "createId")
    @Mapping(target = "createTime", source = "createTime")
    @Mapping(target = "updateId", source = "updateId")
    @Mapping(target = "updateTime", source = "updateTime")
    LocinOrderDetail toDetail(LocinOrder entity);
}
