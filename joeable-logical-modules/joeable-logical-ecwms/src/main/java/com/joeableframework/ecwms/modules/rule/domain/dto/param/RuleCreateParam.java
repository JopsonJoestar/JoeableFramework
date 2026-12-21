package com.joeableframework.ecwms.modules.rule.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "规则配置")
public class RuleCreateParam {

    @Schema(description = "规则名称")
    @NotBlank
    @Size(max = 100)
    private String ruleName;

    @Schema(description = "所属仓库")
    @NotBlank
    @Size(max = 32)
    private String warehouseId;

    @Schema(description = "限定委托人")
    @Size(min = 1, max = 32)
    private String entrusterId;

    @Schema(description = "限定商品")
    @Size(min = 1, max = 32)
    private String skuId;

    @Schema(description = "限定承运商")
    @Size(min = 1, max = 32)
    private String carrierId;

    @Schema(description = "优先级（小值优先）")
    @NotNull
    @PositiveOrZero
    private Integer rulePriority;

    @Schema(description = "定时表达式，空值表示手动")
    @Size(max = 100)
    private String cronExpression;

    @Schema(description = "波次单数上限")
    @Positive
    private Integer maxOrderCount;

    @Schema(description = "备注")
    @Size(max = 500)
    private String remark;

    @Schema(description = "全部执行步骤")
    @NotNull
    @Size(max = 32)
    private List<@NotNull @Valid RuleStepParam> items;
}
