package com.joeableframework.ecwms.modules.cost.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.JobModeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "f_cost_contract_rate")
@Schema(description = "合同费率关系表")
public class CostContractRate extends CrudEntity {

    @TableId(value = "cost_contract_rate_id")
    @Schema(description = "合同费率关系主键")
    private String costContractRateId;

    @TableField(value = "cost_contract_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费合同主键")
    private String costContractId;

    @TableField(value = "cost_rate_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "费率主键")
    private String costRateId;

    @TableField(value = "sku_cost_type", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "适用商品计费分类")
    private String skuCostType;

    @TableField(value = "bonded", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "适用保税属性")
    private Boolean bonded;

    @TableField(value = "job_mode", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "适用作业方式")
    private JobModeEnum jobMode;

    @TableField(value = "rate_priority", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "匹配优先级，较小者优先")
    private Integer ratePriority;

    @TableField(value = "enabled", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "是否启用")
    private Boolean enabled;

    @TableField(value = "remark", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "备注")
    private String remark;
}
