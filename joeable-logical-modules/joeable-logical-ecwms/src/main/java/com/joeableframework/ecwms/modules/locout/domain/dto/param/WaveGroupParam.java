package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "勾选作业组波")
public class WaveGroupParam {

    @Schema(description = "仓库主键")
    @NotBlank @Size(max = 32)
    private String warehouseId;

    @Schema(description = "按规则分组")
    @NotNull
    private Boolean automatic;

    @Schema(description = "已排齐计划的作业")
    @NotEmpty
    private List<@NotNull @Valid ExecutionLineParam> items;

    @Schema(description = "备注")
    @Size(max = 500)
    private String remark;
}
