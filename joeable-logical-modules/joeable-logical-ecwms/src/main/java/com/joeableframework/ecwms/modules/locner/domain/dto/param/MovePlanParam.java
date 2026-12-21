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
@Schema(description = "移仓计划行")
public class MovePlanParam {

    @Schema(description = "库存主键")
    @NotBlank
    @Size(max = 32)
    private String stockItemId;

    @Schema(description = "版本号")
    @NotNull
    private Long version;

    @Schema(description = "计划数量")
    @NotNull
    @Positive
    @Digits(integer = 12, fraction = 6)
    private BigDecimal planQty;

    @Schema(description = "目标库位主键")
    @NotBlank
    @Size(max = 32)
    private String targetWareBinId;

    @Schema(description = "目标托盘，空表示散放")
    @Size(max = 50)
    private String targetPalletNo;
}
