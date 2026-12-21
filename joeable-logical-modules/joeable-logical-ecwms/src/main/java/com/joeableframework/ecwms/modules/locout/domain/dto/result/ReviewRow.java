package com.joeableframework.ecwms.modules.locout.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "复核记录")
public class ReviewRow {

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "作业单主键")
    private String locoutJobId;

    @Schema(description = "作业号")
    private String locoutJobNo;

    @Schema(description = "订单号")
    private String locoutOrderNo;

    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "委托人")
    private String entrusterName;

    @Schema(description = "波次主键")
    private String locoutJobWaveId;

    @Schema(description = "库存主键")
    private String stockItemId;

    @Schema(description = "作业任务主键")
    private String locoutJobTaskItemId;

    @Schema(description = "库位")
    private String wareBinCode;

    @Schema(description = "托盘")
    private String palletNo;

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "货主")
    private String shipperName;

    @Schema(description = "批号")
    private String batchNo;

    @Schema(description = "主单位")
    private String qtyUnit;

    @Schema(description = "件数单位")
    private String pieceUnit;

    @Schema(description = "拣货记录主键")
    private String locoutJobPickItemId;

    @Schema(description = "复核记录主键")
    private String locoutJobReviewItemId;

    @Schema(description = "复核方式")
    private String reviewMode;

    @Schema(description = "条码")
    private String barcode;

    @Schema(description = "复核时间")
    private LocalDateTime reviewTime;

    @Schema(description = "复核数量")
    private BigDecimal reviewQty;

    @Schema(description = "复核件数")
    private BigDecimal reviewPiece;

    @Schema(description = "复核体积")
    private BigDecimal reviewVolume;

    @Schema(description = "复核毛重")
    private BigDecimal reviewGrossWeight;

    @Schema(description = "复核净重")
    private BigDecimal reviewNetWeight;

    @Schema(description = "复核面积")
    private BigDecimal reviewArea;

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

    @Schema(description = "出库状态")
    private Integer locoutStatus;

    @Schema(description = "版本号")
    private Long version;

    @Schema(description = "作业版本")
    private Long jobVersion;
}
