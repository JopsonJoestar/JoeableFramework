package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.ChargeScopeEnum;
import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostFormulaEnum;
import com.joeableframework.ecwms.common.enums.CostModeEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.common.enums.CostRateCodeEnum;
import com.joeableframework.ecwms.common.enums.JobModeEnum;
import com.joeableframework.ecwms.common.enums.MinimumCycleEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

@Getter
@Setter
@Schema(description = "费率资料")
public class CostRateDetail extends AuditResult {

    @Schema(description = "费率主键")
    private String costRateId;

    @Schema(description = "乐观锁版本")
    private Long version;

    @Schema(description = "费率编号")
    private String rateNo;

    @Schema(description = "费率名称")
    private String rateName;

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "币别代码")
    private String currencyCode;

    @Schema(description = "收支方向")
    private CostDirectionEnum ieTag;

    @Schema(description = "仓库当地生效首日")
    private LocalDate effectiveStartTime;

    @Schema(description = "仓库当地截止日（不含）")
    private LocalDate effectiveEndTime;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "收费项目")
    private CostRateCodeEnum costRateCode;

    @Schema(description = "计费模式")
    private CostModeEnum costMode;

    @Schema(description = "计费依据")
    private CostBasisEnum costBasis;

    @Schema(description = "计费单位代码")
    private String costUnit;

    @Schema(description = "计费范围")
    private ChargeScopeEnum chargeScope;

    @Schema(description = "计价方式")
    private CostFormulaEnum formulaCode;

    @Schema(description = "单价")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal price;

    @Schema(description = "最低收费")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal minimumAmount;

    @Schema(description = "仓租最低收费周期")
    private MinimumCycleEnum minimumCycle;

    @Schema(description = "商品计费分类")
    private String skuCostType;

    @Schema(description = "保税属性")
    private Boolean bonded;

    @Schema(description = "作业方式")
    private JobModeEnum jobMode;

    @Schema(description = "适用业务节点")
    private List<CostNodeEnum> businessNodes;

    @Schema(description = "仓库名称")
    private String warehouseName;

    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @Schema(description = "审核人")
    private String auditId;

    @Schema(description = "费率明细")
    private List<CostRateRangeRow> ranges;
}
