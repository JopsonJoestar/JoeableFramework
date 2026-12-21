package com.joeableframework.ecwms.modules.locin.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;



@Getter
@Setter
@Schema(description = "推荐上架位置")
public class PlanRecommendParam {

    @Schema(description = "作业主键")
    @NotBlank
    @Size(max = 32)
    private String locinJobId;

    @Schema(description = "待上架库存主键")
    @NotBlank
    @Size(max = 32)
    private String stockItemId;
}
