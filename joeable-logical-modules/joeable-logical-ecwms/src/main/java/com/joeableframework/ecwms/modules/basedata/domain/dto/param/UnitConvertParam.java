package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "计量单位换算试算")
public class UnitConvertParam {

    @NotBlank
    @Size(min = 3, max = 3)
    @Schema(description = "原单位代码")
    private String sourceCode;

    @NotBlank
    @Size(min = 3, max = 3)
    @Schema(description = "目标单位代码")
    private String targetCode;

    @NotNull
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "待换算数量")
    private BigDecimal quantity;
}
