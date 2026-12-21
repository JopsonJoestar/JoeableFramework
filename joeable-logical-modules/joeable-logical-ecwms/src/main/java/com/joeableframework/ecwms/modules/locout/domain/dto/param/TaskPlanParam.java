package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "批量确认或取消拣货计划")
public class TaskPlanParam {

    @NotBlank
    @Size(max = 64)
    @Schema(description = "业务执行标识")
    private String eventKey;

    @NotEmpty
    @Schema(description = "按预览执行顺序勾选的任务")
    private List<@Valid @NotNull TaskPlanLineParam> items;
}
