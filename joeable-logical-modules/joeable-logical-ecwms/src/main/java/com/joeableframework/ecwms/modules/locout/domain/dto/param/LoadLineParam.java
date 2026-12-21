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
@Schema(description = "装车选择")
public class LoadLineParam {

    @Schema(description = "记录主键")
    @NotBlank @Size(max = 32)
    private String id;

    @Schema(description = "版本号")
    @NotNull
    private Long version;

    @Schema(description = "按复核明细实装件数")
    @Positive @Digits(integer = 12, fraction = 6)
    private BigDecimal piece;
}
