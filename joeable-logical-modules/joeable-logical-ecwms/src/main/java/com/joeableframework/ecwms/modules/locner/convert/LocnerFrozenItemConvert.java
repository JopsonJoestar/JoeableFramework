package com.joeableframework.ecwms.modules.locner.convert;

import com.joeableframework.ecwms.modules.locner.domain.dto.result.FrozenItemRow;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerFrozenItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface LocnerFrozenItemConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "stockItemId", source = "line.stockItemId")
    @Mapping(target = "qtyUnit", source = "line.qtyUnit")
    @Mapping(target = "locnerFrozenItemId", source = "line.locnerFrozenItemId")
    @Mapping(target = "wareBinCode", source = "line.wareBinCode")
    @Mapping(target = "palletNo", source = "line.palletNo")
    @Mapping(target = "frozenQty", source = "line.frozenQty")
    @Mapping(target = "frozenPiece", source = "line.frozenPiece")
    @Mapping(target = "unfrozenQty", source = "line.unfrozenQty")
    @Mapping(target = "unfrozenReason", source = "line.unfrozenReason")
    @Mapping(target = "unfrozenTime", source = "line.unfrozenTime")
    @Mapping(target = "stockOriginId", source = "stock.stockOriginId")
    @Mapping(target = "stockVersion", source = "stock.version")
    @Mapping(target = "qcStatus", source = "stock.qcStatus")
    @Mapping(target = "skuCode", source = "origin.skuCode")
    @Mapping(target = "skuName", source = "origin.skuName")
    @Mapping(target = "batchNo", source = "origin.batchNo")
    @Mapping(target = "shipperName", source = "shipperName")
    FrozenItemRow toRow(LocnerFrozenItem line, StockItem stock, StockOrigin origin, String shipperName);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "stockItemId", source = "stockItemId")
    @Mapping(target = "sysOrgCode", source = "sysOrgCode")
    @Mapping(target = "pieceUnit", source = "pieceUnit")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "volumeUnit", source = "volumeUnit")
    @Mapping(target = "weightUnit", source = "weightUnit")
    @Mapping(target = "wareBinId", source = "wareBinId")
    @Mapping(target = "palletNo", source = "palletNo")
    LocnerFrozenItem toEntity(StockItem stock);
}
