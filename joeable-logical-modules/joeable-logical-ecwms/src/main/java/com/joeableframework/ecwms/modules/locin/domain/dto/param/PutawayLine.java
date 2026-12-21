package com.joeableframework.ecwms.modules.locin.domain.dto.param;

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
@Schema(description = "上架数量和目标位置")
public class PutawayLine {

    @Schema(description = "待上架库存主键")
    @NotBlank
    @Size(max = 32)
    private String stockItemId;

    @Schema(description = "实际库位主键")
    @NotBlank
    @Size(max = 32)
    private String wareBinId;

    @Schema(description = "主单位数量")
    @NotNull
    @Positive
    @Digits(integer = 12, fraction = 6)
    private BigDecimal qty;

    @Schema(description = "实际托盘，留空表示散放")
    @Size(max = 50)
    private String palletNo;
}
