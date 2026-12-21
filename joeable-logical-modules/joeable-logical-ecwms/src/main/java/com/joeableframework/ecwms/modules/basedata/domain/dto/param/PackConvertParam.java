package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "包装换算试算")
public class PackConvertParam {

    @Schema(description = "包装主键")
    @NotBlank
    @Size(max = 32)
    private String packId;

    @Schema(description = "主单位数量")
    @Digits(integer = 12, fraction = 6)
    @PositiveOrZero
    private BigDecimal mainQty;

    @Schema(description = "内包装数量")
    @Digits(integer = 12, fraction = 6)
    @PositiveOrZero
    private BigDecimal innerQty;

    @Schema(description = "外包装数量")
    @Digits(integer = 12, fraction = 6)
    @PositiveOrZero
    private BigDecimal outerQty;

    @Schema(description = "托盘数量")
    @Digits(integer = 12, fraction = 6)
    @PositiveOrZero
    private BigDecimal palletQty;
}
