package com.joeableframework.ecwms.modules.locin.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Schema(description = "条码匹配的待收作业任务")
public class TaskScan {

    @Schema(description = "作业任务主键")
    private String locinJobTaskItemId;

    @Schema(description = "商品主键")
    private String skuId;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "货主主键")
    private String shipperId;

    @Schema(description = "货主")
    private String shipperName;

    @Schema(description = "批号")
    private String batchNo;

    @Schema(description = "托盘号")
    private String palletNo;

    @Schema(description = "主单位代码")
    private String qtyUnit;

    @Schema(description = "件数单位代码")
    private String pieceUnit;

    @Schema(description = "生产日期")
    private LocalDate productionDate;

    @Schema(description = "到期日期")
    private LocalDate expiryDate;

    @Schema(description = "原产国")
    private String countryCode;

    @Schema(description = "任务件数")
    private BigDecimal taskPiece;

    @Schema(description = "任务数量")
    private BigDecimal taskQty;

    @Schema(description = "实收数量")
    private BigDecimal actQty;

    @Schema(description = "实收件数")
    private BigDecimal actPiece;

    @Schema(description = "本次扫码带出的主数量")
    private BigDecimal quantity;

    @Schema(description = "包装快照中每件对应的主单位数量")
    private BigDecimal pieceQuantity;

    @Schema(description = "主数量精度")
    private Integer decimalPlaces;

    @Schema(description = "任务体积")
    private BigDecimal taskVolume;

    @Schema(description = "任务毛重")
    private BigDecimal taskGrossWeight;

    @Schema(description = "任务净重")
    private BigDecimal taskNetWeight;

    @Schema(description = "包装主键")
    private String packId;
}
