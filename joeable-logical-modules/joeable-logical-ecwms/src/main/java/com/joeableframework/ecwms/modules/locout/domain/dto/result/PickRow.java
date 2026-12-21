package com.joeableframework.ecwms.modules.locout.domain.dto.result;

import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionLineParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Schema(description = "拣货执行明细")
public class PickRow {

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

    @Schema(description = "版本号")
    private Long version;

    @Schema(description = "出库状态")
    private Integer locoutStatus;

    @Schema(description = "波次号")
    private String locoutJobWaveNo;

    @Schema(description = "复核库位")
    private String targetWareBinCode;

    @Schema(description = "实拣托盘")
    private String targetPalletNo;

    @Schema(description = "异常原因")
    private String exceptionReason;

    @Schema(description = "调整说明")
    private String adjustReason;

    @Schema(description = "分配依据")
    private String ruleSnapshot;

    @Schema(description = "收货时间")
    private LocalDateTime receiveTime;

    @Schema(description = "实拣时间")
    private LocalDateTime pickTime;

    @Schema(description = "拣货次序")
    private Integer pickOrder;

    @Schema(description = "可合拣组标识")
    private String groupId;

    @Schema(description = "合拣明细")
    private List<ExecutionLineParam> members;

    @Schema(description = "计划数量")
    private BigDecimal planQty;

    @Schema(description = "计划件数")
    private BigDecimal planPiece;

    @Schema(description = "计划体积")
    private BigDecimal planVolume;

    @Schema(description = "计划毛重")
    private BigDecimal planGrossWeight;

    @Schema(description = "计划净重")
    private BigDecimal planNetWeight;

    @Schema(description = "计划面积")
    private BigDecimal planArea;

    @Schema(description = "实拣数量")
    private BigDecimal pickQty;

    @Schema(description = "实拣件数")
    private BigDecimal pickPiece;

    @Schema(description = "实拣体积")
    private BigDecimal pickVolume;

    @Schema(description = "实拣毛重")
    private BigDecimal pickGrossWeight;

    @Schema(description = "实拣净重")
    private BigDecimal pickNetWeight;

    @Schema(description = "实拣面积")
    private BigDecimal pickArea;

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
}
