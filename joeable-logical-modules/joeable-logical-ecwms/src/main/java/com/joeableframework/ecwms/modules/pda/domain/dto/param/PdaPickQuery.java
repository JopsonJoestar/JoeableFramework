package com.joeableframework.ecwms.modules.pda.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "手持按单或波次定位拣货明细")
public class PdaPickQuery {

    @Schema(description = "所属仓库")
    @NotBlank @Size(max = 32)
    private String warehouseId;

    @Schema(description = "扫描单号")
    @NotBlank @Size(max = 80)
    private String number;

    @Schema(description = "是否按波次")
    @NotNull
    private Boolean wave;
}
