package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "波次作废")
public class WaveCancelParam {

    @Schema(description = "仓库主键")
    @NotBlank @Size(max = 32)
    private String warehouseId;

    @Schema(description = "波次主键")
    @NotBlank @Size(max = 32)
    private String locoutJobWaveId;

    @Schema(description = "版本号")
    @NotNull
    private Long version;

    @Schema(description = "原因")
    @NotBlank @Size(max = 500)
    private String reason;
}
