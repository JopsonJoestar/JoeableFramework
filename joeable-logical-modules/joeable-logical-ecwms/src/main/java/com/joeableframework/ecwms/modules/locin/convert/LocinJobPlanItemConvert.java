package com.joeableframework.ecwms.modules.locin.convert;

import com.joeableframework.ecwms.modules.locin.domain.dto.result.PlanRecord;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobPlanItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface LocinJobPlanItemConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "pieceUnit", source = "source.pieceUnit")
    @Mapping(target = "qtyUnit", source = "source.qtyUnit")
    @Mapping(target = "weightUnit", source = "source.weightUnit")
    @Mapping(target = "volumeUnit", source = "source.volumeUnit")
    @Mapping(target = "areaUnit", source = "source.areaUnit")
    @Mapping(target = "sysOrgCode", source = "source.sysOrgCode")
    @Mapping(target = "sourceStockItemId", source = "source.stockItemId")
    @Mapping(target = "locinStatus", constant = "ASSIGNED")
    LocinJobPlanItem toEntity(StockItem source);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locinJobPlanItemId", source = "plan.locinJobPlanItemId")
    @Mapping(target = "stockItemId", source = "plan.sourceStockItemId")
    @Mapping(target = "planWareBinCode", source = "plan.planWareBinCode")
    @Mapping(target = "planQty", source = "plan.planQty")
    @Mapping(target = "planPiece", source = "plan.planPiece")
    @Mapping(target = "putQty", source = "plan.putQty")
    @Mapping(target = "qtyUnit", source = "plan.qtyUnit")
    @Mapping(target = "pieceUnit", source = "plan.pieceUnit")
    @Mapping(target = "locinStatus", source = "plan.locinStatus")
    @Mapping(target = "createTime", source = "plan.createTime")
    @Mapping(target = "palletNo", source = "source.palletNo")
    @Mapping(target = "qcStatus", source = "source.qcStatus")
    @Mapping(target = "skuCode", source = "origin.skuCode")
    @Mapping(target = "skuName", source = "origin.skuName")
    @Mapping(target = "batchNo", source = "origin.batchNo")
    PlanRecord toRow(LocinJobPlanItem plan, StockItem source, StockOrigin origin);
}
