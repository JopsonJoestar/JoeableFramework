package com.joeableframework.ecwms.modules.cost.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "f_cost_rate_range")
@Schema(description = "费率区间表")
public class CostRateRange extends CrudEntity {

    @TableId(value = "cost_rate_range_id")
    @Schema(description = "费率区间主键")
    private String costRateRangeId;

    @TableField(value = "cost_rate_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "费率主键")
    private String costRateId;

    @TableField(value = "range_start", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "区间起始值")
    private BigDecimal rangeStart;

    @TableField(value = "range_end", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "区间结束值")
    private BigDecimal rangeEnd;

    @TableField(value = "price", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "单价")
    private BigDecimal price;

    @TableField(value = "range_order", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "区间顺序")
    private Integer rangeOrder;

    @TableField(value = "remark", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "备注")
    private String remark;
}
