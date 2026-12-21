package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "明细选择")
public class ExecutionLineParam {

    @Schema(description = "记录主键")
    @NotBlank @Size(max = 32)
    private String id;

    @Schema(description = "版本号")
    @NotNull
    private Long version;
}
