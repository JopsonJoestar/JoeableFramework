package com.joeableframework.ecwms.modules.locin.domain.dto.param;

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
@Schema(description = "确认上架计划")
public class PlanCreateParam {

    @Schema(description = "作业主键")
    @NotBlank
    @Size(max = 32)
    private String locinJobId;

    @Schema(description = "作业版本")
    @NotNull
    private Long version;

    @Schema(description = "待上架库存主键")
    @NotBlank
    @Size(max = 32)
    private String stockItemId;

    @Schema(description = "计划库位及数量")
    @NotEmpty
    @Size(max = 1000)
    private List<@NotNull @Valid PlanLine> items;
}
