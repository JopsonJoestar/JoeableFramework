package com.joeableframework.ecwms.modules.rule.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.MeasureDimensionEnum;
import com.joeableframework.ecwms.common.enums.MissingExpiryPolicyEnum;
import com.joeableframework.ecwms.common.enums.RuleCodeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "b_pick_rule_item")
@Schema(description = "拣货规则步骤")
public class PickRuleItem extends CrudEntity implements RuleItemData {

    @TableId(value = "pick_rule_item_id")
    @Schema(description = "步骤主键")
    private String ruleItemId;

    @TableField(value = "pick_rule_id")
    @Schema(description = "规则主键")
    private String ruleId;

    @TableField(value = "rule_code")
    @Schema(description = "规则项目")
    private RuleCodeEnum ruleCode;

    @TableField(value = "rule_params")
    @Schema(description = "参数对象")
    private String ruleParams;

    @TableField(value = "rule_order")
    @Schema(description = "执行顺序")
    private Integer ruleOrder;

    @TableField(value = "measure_dimension")
    @Schema(description = "作业计量维度")
    private MeasureDimensionEnum measureDimension;

    @TableField(value = "missing_expiry_policy")
    @Schema(description = "缺失效期策略")
    private MissingExpiryPolicyEnum missingExpiryPolicy;

    @TableField(value = "enabled")
    @Schema(description = "启用状态")
    private Boolean enabled;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
