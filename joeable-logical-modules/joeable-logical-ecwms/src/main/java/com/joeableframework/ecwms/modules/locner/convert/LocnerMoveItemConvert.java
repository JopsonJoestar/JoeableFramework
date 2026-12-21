package com.joeableframework.ecwms.modules.locner.convert;

import com.joeableframework.ecwms.modules.locner.domain.dto.result.MoveItemRow;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMoveItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface LocnerMoveItemConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "stockItemId", source = "line.stockItemId")
    @Mapping(target = "qtyUnit", source = "line.qtyUnit")
    @Mapping(target = "locnerMoveItemId", source = "line.locnerMoveItemId")
    @Mapping(target = "sourceWareBinId", source = "line.sourceWareBinId")
    @Mapping(target = "sourceWareBinCode", source = "line.sourceWareBinCode")
    @Mapping(target = "targetWareBinId", source = "line.targetWareBinId")
    @Mapping(target = "targetWareBinCode", source = "line.targetWareBinCode")
    @Mapping(target = "sourcePalletNo", source = "line.sourcePalletNo")
    @Mapping(target = "targetPalletNo", source = "line.targetPalletNo")
    @Mapping(target = "planQty", source = "line.planQty")
    @Mapping(target = "planPiece", source = "line.planPiece")
    @Mapping(target = "moveQty", source = "line.moveQty")
    @Mapping(target = "movePiece", source = "line.movePiece")
    @Mapping(target = "cancelQty", source = "line.cancelQty")
    @Mapping(target = "moveTime", source = "line.moveTime")
    @Mapping(target = "stockOriginId", source = "stock.stockOriginId")
    @Mapping(target = "stockVersion", source = "stock.version")
    @Mapping(target = "qcStatus", source = "stock.qcStatus")
    @Mapping(target = "skuCode", source = "origin.skuCode")
    @Mapping(target = "skuName", source = "origin.skuName")
    @Mapping(target = "batchNo", source = "origin.batchNo")
    @Mapping(target = "shipperName", source = "shipperName")
    MoveItemRow toRow(LocnerMoveItem line, StockItem stock, StockOrigin origin, String shipperName);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "stockItemId", source = "stockItemId")
    @Mapping(target = "sysOrgCode", source = "sysOrgCode")
    @Mapping(target = "pieceUnit", source = "pieceUnit")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "volumeUnit", source = "volumeUnit")
    @Mapping(target = "weightUnit", source = "weightUnit")
    @Mapping(target = "areaUnit", source = "areaUnit")
    @Mapping(target = "sourceWareBinId", source = "wareBinId")
    @Mapping(target = "sourcePalletNo", source = "palletNo")
    LocnerMoveItem toEntity(StockItem stock);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "stockOriginId", source = "stockOriginId")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "sysOrgCode", source = "sysOrgCode")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "shipperId", source = "shipperId")
    @Mapping(target = "skuId", source = "skuId")
    @Mapping(target = "stockStage", source = "stockStage")
    @Mapping(target = "qcStatus", source = "qcStatus")
    @Mapping(target = "pieceUnit", source = "pieceUnit")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "volumeUnit", source = "volumeUnit")
    @Mapping(target = "weightUnit", source = "weightUnit")
    @Mapping(target = "areaUnit", source = "areaUnit")
    @Mapping(target = "putTime", source = "putTime")
    StockItem toTarget(StockItem stock);
}
