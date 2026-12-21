package com.joeableframework.ecwms.modules.rule.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "完整修改规则")
public class RuleUpdateParam {

    @Schema(description = "规则主键")
    @NotBlank
    @Size(max = 32)
    private String ruleId;

    @Schema(description = "主表版本")
    @NotNull
    @PositiveOrZero
    private Long version;

    @Schema(description = "配置")
    @NotNull
    @Valid
    private RuleCreateParam config;
}
