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
@Schema(description = "实际移仓明细")
public class MoveExecutionParam {

    @Schema(description = "移仓明细主键")
    @NotBlank
    @Size(max = 32)
    private String locnerMoveItemId;

    @Schema(description = "目标库位主键")
    @NotBlank
    @Size(max = 32)
    private String targetWareBinId;

    @Schema(description = "本次移仓数量")
    @NotNull
    @Positive
    @Digits(integer = 12, fraction = 6)
    private BigDecimal moveQty;
}
