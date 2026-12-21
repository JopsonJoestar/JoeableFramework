package com.joeableframework.ecwms.modules.locout.convert;

import com.joeableframework.ecwms.modules.locout.domain.dto.result.LoadRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.ReviewDetail;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobPickItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobReviewItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoad;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoadItem;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.OrderSample;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ExecutionConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locoutJobId", source = "locoutJobId")
    @Mapping(target = "locoutJobTaskItemId", source = "locoutJobTaskItemId")
    @Mapping(target = "sysOrgCode", source = "sysOrgCode")
    @Mapping(target = "areaUnit", source = "areaUnit")
    @Mapping(target = "pieceUnit", source = "pieceUnit")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "volumeUnit", source = "volumeUnit")
    @Mapping(target = "weightUnit", source = "weightUnit")
    @Mapping(target = "pickRuleId", source = "pickRuleId")
    @Mapping(target = "ruleSnapshot", source = "ruleSnapshot")
    @Mapping(target = "stockItemId", source = "stockItemId")
    @Mapping(target = "sourceStockUsedId", source = "sourceStockUsedId")
    @Mapping(target = "wareBinId", source = "wareBinId")
    @Mapping(target = "wareBinCode", source = "wareBinCode")
    @Mapping(target = "palletNo", source = "palletNo")
    @Mapping(target = "itemExtJson", source = "itemExtJson")
    @Mapping(target = "parentPickItemId", source = "locoutJobPickItemId")
    LocoutJobPickItem remainder(LocoutJobPickItem line);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "sysOrgCode", source = "sysOrgCode")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "shipperId", source = "shipperId")
    @Mapping(target = "skuId", source = "skuId")
    @Mapping(target = "qcStatus", source = "qcStatus")
    @Mapping(target = "stockOriginId", source = "stockOriginId")
    @Mapping(target = "putTime", source = "putTime")
    @Mapping(target = "areaUnit", source = "areaUnit")
    @Mapping(target = "pieceUnit", source = "pieceUnit")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "volumeUnit", source = "volumeUnit")
    @Mapping(target = "weightUnit", source = "weightUnit")
    StockItem target(StockItem source);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locoutJobId", source = "locoutJobId")
    @Mapping(target = "locoutJobTaskItemId", source = "locoutJobTaskItemId")
    @Mapping(target = "sysOrgCode", source = "sysOrgCode")
    @Mapping(target = "areaUnit", source = "areaUnit")
    @Mapping(target = "pieceUnit", source = "pieceUnit")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "volumeUnit", source = "volumeUnit")
    @Mapping(target = "weightUnit", source = "weightUnit")
    @Mapping(target = "locoutJobPickItemId", source = "locoutJobPickItemId")
    @Mapping(target = "itemExtJson", source = "itemExtJson")
    @Mapping(target = "wareBinId", source = "targetWareBinId")
    @Mapping(target = "wareBinCode", source = "targetWareBinCode")
    @Mapping(target = "palletNo", source = "targetPalletNo")
    @Mapping(target = "stockItemId", source = "targetStockItemId")
    @Mapping(target = "stockUsedId", source = "targetStockUsedId")
    LocoutJobReviewItem toEntity(LocoutJobPickItem line);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locoutJobId", source = "locoutJobId")
    @Mapping(target = "locoutJobTaskItemId", source = "locoutJobTaskItemId")
    @Mapping(target = "sysOrgCode", source = "sysOrgCode")
    @Mapping(target = "areaUnit", source = "areaUnit")
    @Mapping(target = "pieceUnit", source = "pieceUnit")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "volumeUnit", source = "volumeUnit")
    @Mapping(target = "weightUnit", source = "weightUnit")
    @Mapping(target = "locoutJobPickItemId", source = "locoutJobPickItemId")
    @Mapping(target = "locoutJobReviewItemId", source = "locoutJobReviewItemId")
    @Mapping(target = "wareBinId", source = "wareBinId")
    @Mapping(target = "wareBinCode", source = "wareBinCode")
    @Mapping(target = "palletNo", source = "palletNo")
    @Mapping(target = "stockItemId", source = "stockItemId")
    @Mapping(target = "stockUsedId", source = "stockUsedId")
    @Mapping(target = "itemExtJson", source = "itemExtJson")
    LocoutLoadItem toEntity(LocoutJobReviewItem review);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locoutJobId", source = "locoutJobId")
    @Mapping(target = "locoutJobNo", source = "locoutJobNo")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "locoutJobWaveId", source = "locoutJobWaveId")
    @Mapping(target = "locoutOrderNo", source = "locoutOrderNo")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "expressCode", source = "expressCode")
    @Mapping(target = "expressNo", source = "expressNo")
    @Mapping(target = "version", source = "version")
    @Mapping(target = "locoutStatus", source = "locoutStatus.code")
    ReviewDetail toDetail(LocoutJob job);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locoutLoadId", source = "locoutLoadId")
    @Mapping(target = "locoutLoadNo", source = "locoutLoadNo")
    @Mapping(target = "vehicleId", source = "vehicleId")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "vehicleNo", source = "vehicleNo")
    @Mapping(target = "driverName", source = "driverName")
    @Mapping(target = "totalQty", source = "totalQty")
    @Mapping(target = "totalPiece", source = "totalPiece")
    @Mapping(target = "pieceUnit", source = "pieceUnit")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "loadTime", source = "loadTime")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "version", source = "version")
    @Mapping(target = "locoutStatus", source = "locoutStatus.code")
    @Mapping(target = "selectionMode", source = "selectionMode.code")
    LoadRow toDetail(LocoutLoad load);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "carrierId", source = "carrierId")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "bonded", source = "bonded")
    @Mapping(target = "locoutType", source = "locoutType")
    @Mapping(target = "platform", source = "platformCode")
    @Mapping(target = "express", source = "expressCode")
    @Mapping(target = "consignee", source = "consigneeName")
    @Mapping(target = "vehicle", source = "vehicleNo")
    @Mapping(target = "sending", source = "sendingTime")
    @Mapping(target = "delivery", source = "deliveringTime")
    OrderSample toSample(LocoutJob job);
}
