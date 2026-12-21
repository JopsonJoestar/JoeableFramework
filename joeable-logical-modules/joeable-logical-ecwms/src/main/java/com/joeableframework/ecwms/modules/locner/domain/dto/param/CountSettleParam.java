package com.joeableframework.ecwms.modules.locner.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "盘点差异审核")
public class CountSettleParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "盘点单主键")
    private String locnerCountId;

    @NotNull
    @Schema(description = "版本")
    private Long version;

    @NotBlank
    @Size(max = 96)
    @Schema(description = "执行键")
    private String requestKey;

    @Size(max = 2000)
    @NotNull
    @Schema(description = "按库存来源分摊的盘亏")
    private List<@Valid @NotNull CountAllocationParam> allocations;

    @Size(max = 500)
    @Schema(description = "差异原因")
    private String reason;
}
