package com.joeableframework.ecwms.modules.locner.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "盘亏来源分摊")
public class CountAllocationParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "盘点明细主键")
    private String locnerCountItemId;

    @NotNull
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "盘亏数量")
    private BigDecimal lossQty;
}
