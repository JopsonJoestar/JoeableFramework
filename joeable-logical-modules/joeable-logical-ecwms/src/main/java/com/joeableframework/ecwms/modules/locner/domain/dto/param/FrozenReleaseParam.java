package com.joeableframework.ecwms.modules.locner.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "按原单解冻")
public class FrozenReleaseParam {

    @Schema(description = "仓库主键")
    @NotBlank
    @Size(max = 32)
    private String warehouseId;

    @Schema(description = "冻结单主键")
    @NotBlank
    @Size(max = 32)
    private String locnerFrozenId;

    @Schema(description = "版本号")
    @NotNull
    private Long version;

    @Schema(description = "同一提交及重试的唯一标识")
    @NotBlank
    @Size(max = 64)
    private String eventKey;

    @Schema(description = "原因")
    @NotBlank
    @Size(max = 500)
    private String reason;

    @Schema(description = "操作明细")
    @NotEmpty
    @Size(max = 1000)
    private List<@Valid @NotNull FrozenReleaseItemParam> items;
}
