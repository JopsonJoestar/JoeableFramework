package com.joeableframework.ecwms.modules.cost.domain.dto.param;

import com.joeableframework.ecwms.common.enums.JobModeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "合同费率配置")
public class CostContractRateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "费率主键")
    private String costRateId;

    @NotNull
    @PositiveOrZero
    @Schema(description = "匹配优先级")
    private Integer ratePriority;

    @Size(max = 30)
    @Schema(description = "商品计费分类")
    private String skuCostType;

    @Schema(description = "保税属性")
    private Boolean bonded;

    @Schema(description = "作业方式")
    private JobModeEnum jobMode;

    @NotNull
    @Schema(description = "是否启用")
    private Boolean enabled;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;
}
