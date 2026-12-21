package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "可带入的理论容量（单位关系不明确时留空）")
public class WareBinCapacityResult {

    @Schema(description = "理论面积")
    private BigDecimal area;

    @Schema(description = "面积单位")
    private String areaUnit;

    @Schema(description = "面积单位符号或名称")
    private String areaLabel;

    @Schema(description = "理论体积")
    private BigDecimal volume;

    @Schema(description = "体积单位")
    private String volumeUnit;

    @Schema(description = "体积单位符号或名称")
    private String volumeLabel;
}
