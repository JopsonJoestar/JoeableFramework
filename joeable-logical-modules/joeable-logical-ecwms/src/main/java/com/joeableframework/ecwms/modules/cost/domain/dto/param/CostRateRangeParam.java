package com.joeableframework.ecwms.modules.cost.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "费率阶梯")
public class CostRateRangeParam {

    @NotNull
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "区间下限（含）")
    private BigDecimal rangeStart;

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "区间上限（不含）")
    private BigDecimal rangeEnd;

    @NotNull
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "区间单价")
    private BigDecimal price;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;
}
