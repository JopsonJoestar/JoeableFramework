package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "扩展字段选项")
public class ExtFieldOption {

    @Schema(description = "选项编码")
    @NotBlank
    private String code;

    @Schema(description = "显示名称")
    @NotBlank
    private String label;
}
