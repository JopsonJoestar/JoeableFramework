package com.joeableframework.ecwms.modules.rule.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@Schema(description = "规则试算结果")
public class RuleTrial {

    @Schema(description = "本次使用的完整规则")
    private List<RuleRow> snapshots;

    @Schema(description = "候选明细")
    private List<Candidate> candidates;

    @Schema(description = "执行过程")
    private List<TrialStep> steps;

    @Schema(description = "推荐明细")
    private List<Allocation> allocations;

    @Schema(description = "波次及分组依据")
    private List<WaveGroup> waves;

    @Schema(description = "已验证的波次委托人和承运商名称")
    private Map<String, String> customerNames = Map.of();

    @Schema(description = "仓库时区下的后续触发时间")
    private List<String> triggers;

    @Schema(description = "申请数量或订单数")
    private BigDecimal requested;

    @Schema(description = "已安排")
    private BigDecimal assigned;

    @Schema(description = "未安排")
    private BigDecimal remaining;
}
