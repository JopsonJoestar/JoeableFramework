package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "拣货计划预览")
public class TaskPlanPreviewParam {

    @NotEmpty
    @Schema(description = "按执行顺序勾选的任务")
    private List<@Valid @NotNull TaskPlanLineParam> items;
}
