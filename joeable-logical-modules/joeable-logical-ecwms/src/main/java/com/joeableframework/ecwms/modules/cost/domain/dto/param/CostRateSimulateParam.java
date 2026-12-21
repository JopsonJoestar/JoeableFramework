package com.joeableframework.ecwms.modules.cost.domain.dto.param;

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
@Schema(description = "费率试算")
public class CostRateSimulateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "费率主键")
    private String costRateId;

    @NotNull
    @PositiveOrZero
    @Schema(description = "乐观锁版本")
    private Long version;

    @NotNull
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "计费数量")
    private BigDecimal value;
}
