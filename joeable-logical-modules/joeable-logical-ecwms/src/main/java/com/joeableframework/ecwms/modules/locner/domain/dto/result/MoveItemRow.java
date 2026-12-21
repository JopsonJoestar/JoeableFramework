package com.joeableframework.ecwms.modules.locner.domain.dto.result;

import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "移仓明细")
public class MoveItemRow {

    @Schema(description = "库存主键")
    private String stockItemId;

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "货主名称")
    private String shipperName;

    @Schema(description = "库存来源")
    private String stockOriginId;

    @Schema(description = "批次")
    private String batchNo;

    @Schema(description = "品质")
    private QcStatusEnum qcStatus;

    @Schema(description = "数量单位")
    private String qtyUnit;

    @Schema(description = "库存当前版本")
    private Long stockVersion;

    @Schema(description = "来源库存当前未占用且未冻结数量")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal freeQty;

    @Schema(description = "移仓明细主键")
    private String locnerMoveItemId;

    @Schema(description = "来源库位主键")
    private String sourceWareBinId;

    @Schema(description = "来源库位编码")
    private String sourceWareBinCode;

    @Schema(description = "来源托盘")
    private String sourcePalletNo;

    @Schema(description = "目标库位主键")
    private String targetWareBinId;

    @Schema(description = "目标库位编码")
    private String targetWareBinCode;

    @Schema(description = "目标托盘")
    private String targetPalletNo;

    @Schema(description = "计划数量")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal planQty;

    @Schema(description = "计划件数")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal planPiece;

    @Schema(description = "已移数量")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal moveQty;

    @Schema(description = "已移件数")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal movePiece;

    @Schema(description = "取消数量")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal cancelQty;

    @Schema(description = "最近执行时间")
    private LocalDateTime moveTime;
}
