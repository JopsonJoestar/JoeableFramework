package com.joeableframework.ecwms.modules.locin.domain.dto.result;

import com.joeableframework.ecwms.modules.rule.domain.dto.result.Allocation;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@Schema(description = "推荐结果")
public class PlanAdvice {

    @Schema(description = "上架规则")
    private String ruleName;

    @Schema(description = "本行可计划数量")
    private BigDecimal qty;

    @Schema(description = "未安排数量")
    private BigDecimal remaining;

    @Schema(description = "推荐库位及各库位可用数量")
    private List<Allocation> allocations;
}
