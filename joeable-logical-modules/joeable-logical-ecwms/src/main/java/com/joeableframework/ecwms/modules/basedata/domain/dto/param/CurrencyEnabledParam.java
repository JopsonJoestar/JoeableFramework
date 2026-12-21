package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "币别启停参数")
public class CurrencyEnabledParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "币别主键")
    private String currencyId;

    @NotNull
    @Schema(description = "是否启用")
    private Boolean enabled;

    @NotNull
    @PositiveOrZero
    @Schema(description = "乐观锁版本号")
    private Long version;
}
