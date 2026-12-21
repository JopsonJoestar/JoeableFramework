package com.joeableframework.ecwms.modules.locout.domain.dto.param;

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
@Schema(description = "指定库存分配量")
public class PlanSourceParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "库存主键")
    private String stockItemId;

    @NotNull
    @Positive
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "指定分配主数量")
    private BigDecimal qty;
}
