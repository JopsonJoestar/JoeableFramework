package com.joeableframework.ecwms.modules.locner.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "本次解冻明细")
public class FrozenReleaseItemParam {

    @Schema(description = "冻结明细主键")
    @NotBlank
    @Size(max = 32)
    private String locnerFrozenItemId;

    @Schema(description = "本次解冻数量")
    @NotNull
    @Positive
    @Digits(integer = 12, fraction = 6)
    private BigDecimal unfrozenQty;
}
