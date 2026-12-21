package com.joeableframework.ecwms.modules.locin.domain.dto.result;

import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "上架计划")
public class PlanRecord {

    @Schema(description = "上架计划主键")
    private String locinJobPlanItemId;

    @Schema(description = "待上架库存主键")
    private String stockItemId;

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "批号")
    private String batchNo;

    @Schema(description = "托盘号")
    private String palletNo;

    @Schema(description = "品质")
    private QcStatusEnum qcStatus;

    @Schema(description = "计划或推荐库位")
    private String planWareBinCode;

    @Schema(description = "计划数量")
    private BigDecimal planQty;

    @Schema(description = "计划件数")
    private BigDecimal planPiece;

    @Schema(description = "已上架数量")
    private BigDecimal putQty;

    @Schema(description = "数量单位")
    private String qtyUnit;

    @Schema(description = "件数单位")
    private String pieceUnit;

    @Schema(description = "上架规则")
    private String ruleName;

    @Schema(description = "执行状态")
    private LocinStatusEnum locinStatus;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
