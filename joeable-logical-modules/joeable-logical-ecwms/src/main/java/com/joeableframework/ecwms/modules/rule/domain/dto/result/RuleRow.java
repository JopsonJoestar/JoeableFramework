package com.joeableframework.ecwms.modules.rule.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleStepParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "规则及快照")
public class RuleRow extends AuditResult {

    @Schema(description = "归属组织")
    private String sysOrgCode;

    @Schema(description = "规则主键")
    private String ruleId;

    @Schema(description = "规则名称")
    private String ruleName;

    @Schema(description = "所属仓库")
    private String warehouseId;

    @Schema(description = "限定委托人")
    private String entrusterId;

    @Schema(description = "限定商品")
    private String skuId;

    @Schema(description = "限定承运商")
    private String carrierId;

    @Schema(description = "优先级（小值优先）")
    private Integer rulePriority;

    @Schema(description = "定时表达式，空值表示手动")
    private String cronExpression;

    @Schema(description = "波次单数上限")
    private Integer maxOrderCount;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "全部执行步骤")
    private List<RuleStepParam> items;

    @Schema(description = "仓库名称")
    private String warehouseName;

    @Schema(description = "委托人名称")
    private String entrusterName;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "承运商名称")
    private String carrierName;

    @Schema(description = "规则启用")
    private Boolean enabled;

    @Schema(description = "版本")
    private Long version;
}
