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
@Schema(description = "本次冻结明细")
public class FrozenItemParam {

    @Schema(description = "库存主键")
    @NotBlank
    @Size(max = 32)
    private String stockItemId;

    @Schema(description = "版本号")
    @NotNull
    private Long version;

    @Schema(description = "冻结数量")
    @NotNull
    @Positive
    @Digits(integer = 12, fraction = 6)
    private BigDecimal frozenQty;
}
