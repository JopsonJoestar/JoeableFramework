package com.joeableframework.ecwms.modules.locout.domain.dto.param;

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
@Schema(description = "更换未拣库存来源")
public class PickReallocateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "原拣货明细主键")
    private String locoutJobPickItemId;

    @NotNull
    @Schema(description = "原拣货明细版本")
    private Long version;

    @NotBlank
    @Size(max = 64)
    @Schema(description = "业务执行标识")
    private String eventKey;

    @NotBlank
    @Size(max = 255)
    @Schema(description = "调整原因")
    private String adjustReason;

    @NotEmpty
    @Schema(description = "新库存来源及数量")
    private List<@Valid @NotNull PlanSourceParam> stocks;
}
