package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "撤销已拣货明细")
public class PickRollbackParam {

    @Schema(description = "仓库主键")
    @NotBlank @Size(max = 32)
    private String warehouseId;

    @Schema(description = "拣货记录主键")
    @NotBlank @Size(max = 32)
    private String locoutJobPickItemId;

    @Schema(description = "版本号")
    @NotNull
    private Long version;

    @Schema(description = "业务执行键")
    @NotBlank @Size(max = 64)
    private String eventKey;
}
