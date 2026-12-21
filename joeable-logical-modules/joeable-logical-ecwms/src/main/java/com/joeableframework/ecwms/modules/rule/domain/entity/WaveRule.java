package com.joeableframework.ecwms.modules.rule.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "b_wave_rule")
@Schema(description = "波次规则")
public class WaveRule extends CrudEntity {

    @TableId(value = "wave_rule_id")
    @Schema(description = "规则主键")
    private String ruleId;

    @TableField(value = "wave_rule_name")
    @Schema(description = "规则名称")
    private String ruleName;

    @TableField(value = "warehouse_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "组织编码")
    private String sysOrgCode;

    @TableField(value = "entruster_id")
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "carrier_id")
    @Schema(description = "承运商主键")
    private String carrierId;

    @TableField(value = "cron_expression")
    @Schema(description = "定时表达式")
    private String cronExpression;

    @TableField(value = "max_order_count")
    @Schema(description = "每波订单上限")
    private Integer maxOrderCount;

    @TableField(value = "rule_priority")
    @Schema(description = "优先级")
    private Integer rulePriority;

    @TableField(value = "enabled")
    @Schema(description = "启用状态")
    private Boolean enabled;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
