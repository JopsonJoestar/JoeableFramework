package com.joeableframework.ecwms.modules.rule.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

@Value
@Schema(description = "执行统计")
public class TrialStep {

    @Schema(description = "步骤或排除原因")
    String reason;

    @Schema(description = "对象数")
    Integer count;
}
