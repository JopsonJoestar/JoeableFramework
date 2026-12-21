package com.joeableframework.ecwms.modules.rule.domain.dto.param;

import com.joeableframework.ecwms.common.enums.MeasureDimensionEnum;
import com.joeableframework.ecwms.common.enums.MissingExpiryPolicyEnum;
import com.joeableframework.ecwms.common.enums.RuleCodeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
@Schema(description = "配置步骤")
public class RuleStepParam {

    @Schema(description = "步骤代码")
    @NotNull
    private RuleCodeEnum ruleCode;

    @Schema(description = "步骤参数")
    @NotNull
    @Size(max = 6)
    private Map<String, Object> ruleParams;

    @Schema(description = "顺序")
    @NotNull
    @Positive
    private Integer ruleOrder;

    @Schema(description = "拣货匹配维度")
    private MeasureDimensionEnum measureDimension;

    @Schema(description = "缺失效期策略")
    private MissingExpiryPolicyEnum missingExpiryPolicy;

    @Schema(description = "步骤启用")
    @NotNull
    private Boolean enabled;

    @Schema(description = "备注")
    @Size(max = 500)
    private String remark;
}
