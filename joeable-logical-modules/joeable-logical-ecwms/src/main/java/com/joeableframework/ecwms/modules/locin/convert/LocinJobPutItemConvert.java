package com.joeableframework.ecwms.modules.locin.convert;

import com.joeableframework.ecwms.modules.locin.domain.dto.result.PendingPutaway;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PutRecord;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobPutItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface LocinJobPutItemConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "pieceUnit", source = "source.pieceUnit")
    @Mapping(target = "qtyUnit", source = "source.qtyUnit")
    @Mapping(target = "weightUnit", source = "source.weightUnit")
    @Mapping(target = "volumeUnit", source = "source.volumeUnit")
    @Mapping(target = "areaUnit", source = "source.areaUnit")
    @Mapping(target = "sysOrgCode", source = "source.sysOrgCode")
    @Mapping(target = "stockOriginId", source = "source.stockOriginId")
    @Mapping(target = "warehouseId", source = "source.warehouseId")
    @Mapping(target = "entrusterId", source = "source.entrusterId")
    @Mapping(target = "shipperId", source = "source.shipperId")
    @Mapping(target = "skuId", source = "source.skuId")
    @Mapping(target = "qcStatus", source = "source.qcStatus")
    @Mapping(target = "stockStage", constant = "STORED")
    @Mapping(target = "usedQty", constant = "0")
    @Mapping(target = "frozenQty", constant = "0")
    StockItem toStored(StockItem source);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "pieceUnit", source = "target.pieceUnit")
    @Mapping(target = "qtyUnit", source = "target.qtyUnit")
    @Mapping(target = "weightUnit", source = "target.weightUnit")
    @Mapping(target = "volumeUnit", source = "target.volumeUnit")
    @Mapping(target = "areaUnit", source = "target.areaUnit")
    @Mapping(target = "sysOrgCode", source = "target.sysOrgCode")
    @Mapping(target = "stockOriginId", source = "target.stockOriginId")
    @Mapping(target = "targetStockItemId", source = "target.stockItemId")
    @Mapping(target = "wareBinId", source = "target.wareBinId")
    @Mapping(target = "palletNo", source = "target.palletNo")
    @Mapping(target = "putTime", source = "target.putTime")
    @Mapping(target = "putQty", source = "target.stockQty")
    @Mapping(target = "putPiece", source = "target.stockPiece")
    @Mapping(target = "putVolume", source = "target.stockVolume")
    @Mapping(target = "putGrossWeight", source = "target.stockGrossWeight")
    @Mapping(target = "putNetWeight", source = "target.stockNetWeight")
    @Mapping(target = "putArea", source = "target.stockArea")
    @Mapping(target = "locinStatus", constant = "STORED")
    LocinJobPutItem toEntity(StockItem target);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "stockItemId", source = "source.stockItemId")
    @Mapping(target = "stockOriginId", source = "source.stockOriginId")
    @Mapping(target = "skuId", source = "source.skuId")
    @Mapping(target = "shipperId", source = "source.shipperId")
    @Mapping(target = "palletNo", source = "source.palletNo")
    @Mapping(target = "qcStatus", source = "source.qcStatus")
    @Mapping(target = "qty", source = "source.stockQty")
    @Mapping(target = "piece", source = "source.stockPiece")
    @Mapping(target = "qtyUnit", source = "source.qtyUnit")
    @Mapping(target = "pieceUnit", source = "source.pieceUnit")
    @Mapping(target = "skuCode", source = "origin.skuCode")
    @Mapping(target = "skuName", source = "origin.skuName")
    @Mapping(target = "batchNo", source = "origin.batchNo")
    @Mapping(target = "receiveTime", source = "origin.receiveTime")
    @Mapping(target = "locinJobActItemId", source = "origin.locinJobActItemId")
    PendingPutaway toPending(StockItem source, StockOrigin origin);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locinJobPutItemId", source = "put.locinJobPutItemId")
    @Mapping(target = "stockOriginId", source = "put.stockOriginId")
    @Mapping(target = "locinJobActItemId", source = "put.locinJobActItemId")
    @Mapping(target = "putTime", source = "put.putTime")
    @Mapping(target = "wareBinCode", source = "put.wareBinCode")
    @Mapping(target = "palletNo", source = "put.palletNo")
    @Mapping(target = "qty", source = "put.putQty")
    @Mapping(target = "piece", source = "put.putPiece")
    @Mapping(target = "qtyUnit", source = "put.qtyUnit")
    @Mapping(target = "pieceUnit", source = "put.pieceUnit")
    @Mapping(target = "warning", source = "put.remark")
    @Mapping(target = "skuCode", source = "origin.skuCode")
    @Mapping(target = "skuName", source = "origin.skuName")
    @Mapping(target = "batchNo", source = "origin.batchNo")
    PutRecord toRow(LocinJobPutItem put, StockOrigin origin);
}
