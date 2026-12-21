package com.joeableframework.ecwms.modules.locout.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "装车来源明细")
public class LoadItemRow {

    @Schema(description = "可装件数")
    private BigDecimal availablePiece;

    @Schema(description = "可装主数量")
    private BigDecimal availableQty;

    @Schema(description = "装车明细主键")
    private String locoutLoadItemId;

    @Schema(description = "复核主键")
    private String locoutJobReviewItemId;

    @Schema(description = "作业单主键")
    private String locoutJobId;

    @Schema(description = "作业号")
    private String locoutJobNo;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "托盘")
    private String palletNo;

    @Schema(description = "主单位")
    private String qtyUnit;

    @Schema(description = "件数单位")
    private String pieceUnit;

    @Schema(description = "计划件数")
    private BigDecimal plannedPiece;

    @Schema(description = "计划数量")
    private BigDecimal plannedQty;

    @Schema(description = "实装数量")
    private BigDecimal loadQty;

    @Schema(description = "实装件数")
    private BigDecimal loadPiece;

    @Schema(description = "实装体积")
    private BigDecimal loadVolume;

    @Schema(description = "实装毛重")
    private BigDecimal loadGrossWeight;

    @Schema(description = "实装净重")
    private BigDecimal loadNetWeight;

    @Schema(description = "实装面积")
    private BigDecimal loadArea;

    @Schema(description = "来源版本")
    private Long sourceVersion;
}
