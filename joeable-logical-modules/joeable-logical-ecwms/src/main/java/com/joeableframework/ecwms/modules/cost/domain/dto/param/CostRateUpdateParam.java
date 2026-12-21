package com.joeableframework.ecwms.modules.cost.domain.dto.param;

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
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "修改费率")
public class CostRateUpdateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "费率主键")
    private String costRateId;

    @NotNull
    @PositiveOrZero
    @Schema(description = "乐观锁版本")
    private Long version;

    @NotBlank
    @Size(max = 60)
    @Schema(description = "费率编号")
    private String rateNo;

    @NotBlank
    @Size(max = 150)
    @Schema(description = "费率名称")
    private String rateName;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @NotBlank
    @Size(max = 3)
    @Schema(description = "币别代码")
    private String currencyCode;

    @NotNull
    @Schema(description = "收支方向")
    private CostDirectionEnum ieTag;

    @NotNull
    @Schema(description = "仓库当地生效首日")
    private LocalDate effectiveStartTime;

    @Schema(description = "仓库当地截止日（不含）")
    private LocalDate effectiveEndTime;

    @NotNull
    @Schema(description = "是否启用")
    private Boolean enabled;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;

    @NotNull
    @Schema(description = "收费项目")
    private CostRateCodeEnum costRateCode;

    @Schema(description = "计费模式")
    private CostModeEnum costMode;

    @NotNull
    @Schema(description = "计费依据")
    private CostBasisEnum costBasis;

    @Size(max = 3)
    @Schema(description = "计费单位代码")
    private String costUnit;

    @NotNull
    @Schema(description = "计费范围")
    private ChargeScopeEnum chargeScope;

    @NotNull
    @Schema(description = "计价方式")
    private CostFormulaEnum formulaCode;

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "单价")
    private BigDecimal price;

    @PositiveOrZero
    @Digits(integer = 14, fraction = 6)
    @Schema(description = "最低收费")
    private BigDecimal minimumAmount;

    @Schema(description = "仓租最低收费周期")
    private MinimumCycleEnum minimumCycle;

    @Size(max = 30)
    @Schema(description = "商品计费分类")
    private String skuCostType;

    @Schema(description = "保税属性")
    private Boolean bonded;

    @Schema(description = "作业方式")
    private JobModeEnum jobMode;

    @NotEmpty
    @Size(max = 21)
    @Schema(description = "适用业务节点")
    private List<@NotNull CostNodeEnum> businessNodes;

    @NotNull
    @Schema(description = "费率明细")
    private List<@NotNull @Valid CostRateRangeParam> ranges;
}
