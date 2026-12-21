package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import com.joeableframework.ecwms.common.enums.ChargeScopeEnum;
import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.common.enums.CostGenerationEnum;
import com.joeableframework.ecwms.common.enums.CostJobTypeEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.common.enums.CostRateCodeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "费用明细及业务依据")
public class BillItemRow {

    @Schema(description = "明细主键")
    private String costItemId;

    @Schema(description = "原费用明细")
    private String originalItemId;

    @Schema(description = "前一版本主键")
    private String previousItemId;

    @Schema(description = "计费版本")
    private Integer revisionNo;

    @Schema(description = "费用单主键")
    private String costId;

    @Schema(description = "费用项目")
    private CostRateCodeEnum costRateCode;

    @Schema(description = "计费节点")
    private CostNodeEnum businessNode;

    @Schema(description = "来源类型")
    private CostGenerationEnum generationType;

    @Schema(description = "作业类型")
    private CostJobTypeEnum locJobType;

    @Schema(description = "作业单号")
    private String locJobNo;

    @Schema(description = "装车单号")
    private String locoutLoadNo;

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "计费范围")
    private ChargeScopeEnum chargeScope;

    @Schema(description = "计费依据")
    private CostBasisEnum costBasis;

    @Schema(description = "计费对象")
    private String billingObject;

    @Schema(description = "计费单位")
    private String costUnit;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "计费数量")
    private BigDecimal costValue;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "单价")
    private BigDecimal price;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "金额")
    private BigDecimal amount;

    @Schema(description = "币别")
    private String currencyCode;

    @Schema(description = "发生时间")
    private LocalDateTime costTime;

    @Schema(description = "调整原因")
    private String adjustReason;

    @Schema(description = "手工补录原因")
    private String manualReason;

    @Schema(description = "业务说明")
    private String remark;

    @Schema(description = "取消时间")
    private LocalDateTime cancelTime;

    @Schema(description = "取消原因")
    private String cancelReason;
}
