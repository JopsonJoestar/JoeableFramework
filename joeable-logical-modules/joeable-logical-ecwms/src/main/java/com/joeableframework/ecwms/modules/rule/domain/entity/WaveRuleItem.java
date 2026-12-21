package com.joeableframework.ecwms.modules.rule.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.RuleCodeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "b_wave_rule_item")
@Schema(description = "波次规则步骤")
public class WaveRuleItem extends CrudEntity implements RuleItemData {

    @TableId(value = "wave_rule_item_id")
    @Schema(description = "步骤主键")
    private String ruleItemId;

    @TableField(value = "wave_rule_id")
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

    @TableField(value = "enabled")
    @Schema(description = "启用状态")
    private Boolean enabled;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
