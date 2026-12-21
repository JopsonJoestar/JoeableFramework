package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "勾选的任务及预览依据")
public class TaskPlanLineParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "任务明细主键")
    private String locoutJobTaskItemId;

    @NotNull
    @Schema(description = "任务版本")
    private Long version;

    @Size(max = 64)
    @Schema(description = "计划预览校验值")
    private String fingerprint;

    @Schema(description = "未匹配规则时人工指定的库存来源")
    private List<@Valid @NotNull PlanSourceParam> stocks;
}
