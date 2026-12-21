package com.joeableframework.ecwms.modules.pda.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "按库位计量单位计算，空值表示无上限或缺少计量资料")
public class PdaLimit {

    @Schema(description = "计量维度")
    private String dimension;

    @Schema(description = "单位")
    private String unit;

    @Schema(description = "上限")
    private BigDecimal maximum;

    @Schema(description = "在用")
    private BigDecimal actual;

    @Schema(description = "未执行计划")
    private BigDecimal planned;

    @Schema(description = "剩余")
    private BigDecimal remaining;
}
