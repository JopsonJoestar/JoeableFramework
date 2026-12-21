package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "波次审核")
public class WaveAuditParam {

    @Schema(description = "仓库主键")
    @NotBlank @Size(max = 32)
    private String warehouseId;

    @Schema(description = "波次主键")
    @NotBlank @Size(max = 32)
    private String locoutJobWaveId;

    @Schema(description = "版本号")
    @NotNull
    private Long version;

    @Schema(description = "是否审核")
    @NotNull
    private Boolean audit;
}
