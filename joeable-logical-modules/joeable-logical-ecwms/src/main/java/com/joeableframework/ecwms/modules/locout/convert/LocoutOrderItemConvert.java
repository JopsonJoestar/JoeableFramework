package com.joeableframework.ecwms.modules.locout.convert;

import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderItemParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutOrderItemRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutOrderItem;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper
public interface LocoutOrderItemConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "shipperId", source = "shipperId")
    @Mapping(target = "supplierId", source = "supplierId")
    @Mapping(target = "skuId", source = "skuId")
    @Mapping(target = "barcode", source = "barcode")
    @Mapping(target = "batchNo", source = "batchNo")
    @Mapping(target = "palletNo", source = "palletNo")
    @Mapping(target = "productionDate", source = "productionDate")
    @Mapping(target = "expiryDate", source = "expiryDate")
    @Mapping(target = "countryCode", source = "countryCode")
    @Mapping(target = "packId", source = "packId")
    @Mapping(target = "pieceUnit", source = "pieceUnit")
    @Mapping(target = "price", source = "price")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "orderPiece", source = "orderPiece")
    @Mapping(target = "orderQty", source = "orderQty")
    @Mapping(target = "orderVolume", source = "orderVolume")
    @Mapping(target = "orderNetWeight", source = "orderNetWeight")
    @Mapping(target = "orderGrossWeight", source = "orderGrossWeight")
    @Mapping(target = "qcStatus", source = "qcStatus")
    LocoutOrderItem toEntity(LocoutOrderItemParam param);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "skuCode", source = "skuCode")
    @Mapping(target = "skuName", source = "skuName")
    @Mapping(target = "skuSpec", source = "skuSpec")
    @Mapping(target = "skuModel", source = "skuModel")
    @Mapping(target = "customerSkuCode", source = "customerSkuCode")
    @Mapping(target = "customsRecordNo", source = "customsRecordNo")
    @Mapping(target = "hsCode", source = "hsCode")
    @Mapping(target = "skuExtJson", source = "skuExtJson")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "volumeUnit", source = "volumeUnit")
    @Mapping(target = "weightUnit", source = "weightUnit")
    void snapshot(Sku sku, @MappingTarget LocoutOrderItem item);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locoutOrderItemId", source = "locoutOrderItemId")
    @Mapping(target = "locoutOrderId", source = "locoutOrderId")
    @Mapping(target = "lineNo", source = "lineNo")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "shipperId", source = "shipperId")
    @Mapping(target = "supplierId", source = "supplierId")
    @Mapping(target = "skuId", source = "skuId")
    @Mapping(target = "skuCode", source = "skuCode")
    @Mapping(target = "customerSkuCode", source = "customerSkuCode")
    @Mapping(target = "skuName", source = "skuName")
    @Mapping(target = "skuSpec", source = "skuSpec")
    @Mapping(target = "skuModel", source = "skuModel")
    @Mapping(target = "barcode", source = "barcode")
    @Mapping(target = "hsCode", source = "hsCode")
    @Mapping(target = "customsRecordNo", source = "customsRecordNo")
    @Mapping(target = "batchNo", source = "batchNo")
    @Mapping(target = "palletNo", source = "palletNo")
    @Mapping(target = "productionDate", source = "productionDate")
    @Mapping(target = "expiryDate", source = "expiryDate")
    @Mapping(target = "countryCode", source = "countryCode")
    @Mapping(target = "qcStatus", source = "qcStatus")
    @Mapping(target = "orderPiece", source = "orderPiece")
    @Mapping(target = "orderQty", source = "orderQty")
    @Mapping(target = "orderVolume", source = "orderVolume")
    @Mapping(target = "orderNetWeight", source = "orderNetWeight")
    @Mapping(target = "orderGrossWeight", source = "orderGrossWeight")
    @Mapping(target = "taskPiece", source = "taskPiece")
    @Mapping(target = "taskQty", source = "taskQty")
    @Mapping(target = "taskVolume", source = "taskVolume")
    @Mapping(target = "taskNetWeight", source = "taskNetWeight")
    @Mapping(target = "taskGrossWeight", source = "taskGrossWeight")
    @Mapping(target = "packId", source = "packId")
    @Mapping(target = "pieceUnit", source = "pieceUnit")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "volumeUnit", source = "volumeUnit")
    @Mapping(target = "weightUnit", source = "weightUnit")
    @Mapping(target = "price", source = "price")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "totalAmount", source = "totalAmount")
    @Mapping(target = "remark", source = "remark")
    @Mapping(target = "version", source = "version")
    @Mapping(target = "locoutStatus", source = "locoutStatus")
    LocoutOrderItemRow toRow(LocoutOrderItem item);
}
