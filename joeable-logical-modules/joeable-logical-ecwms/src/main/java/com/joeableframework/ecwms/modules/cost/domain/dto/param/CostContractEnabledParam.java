package com.joeableframework.ecwms.modules.cost.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "合同启停")
public class CostContractEnabledParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "合同主键")
    private String costContractId;

    @NotNull
    @PositiveOrZero
    @Schema(description = "乐观锁版本")
    private Long version;

    @NotNull
    @Schema(description = "是否启用")
    private Boolean enabled;
}
