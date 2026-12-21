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
@Schema(description = "冻结明细")
public class FrozenItemRow {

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

    @Schema(description = "冻结明细主键")
    private String locnerFrozenItemId;

    @Schema(description = "库位编码")
    private String wareBinCode;

    @Schema(description = "托盘号")
    private String palletNo;

    @Schema(description = "原冻结数量")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal frozenQty;

    @Schema(description = "冻结件数")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal frozenPiece;

    @Schema(description = "累计解冻数量")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal unfrozenQty;

    @Schema(description = "最近解冻原因")
    private String unfrozenReason;

    @Schema(description = "最近解冻时间")
    private LocalDateTime unfrozenTime;
}
