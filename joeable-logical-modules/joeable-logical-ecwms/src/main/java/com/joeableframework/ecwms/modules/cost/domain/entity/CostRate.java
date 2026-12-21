package com.joeableframework.ecwms.modules.cost.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.ChargeScopeEnum;
import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostFormulaEnum;
import com.joeableframework.ecwms.common.enums.CostModeEnum;
import com.joeableframework.ecwms.common.enums.CostRateCodeEnum;
import com.joeableframework.ecwms.common.enums.JobModeEnum;
import com.joeableframework.ecwms.common.enums.MinimumCycleEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "f_cost_rate")
@Schema(description = "费率表")
public class CostRate extends CrudEntity {

    @TableId(value = "cost_rate_id")
    @Schema(description = "费率主键")
    private String costRateId;

    @TableField(value = "rate_name", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "费率名称")
    private String rateName;

    @TableField(value = "rate_no", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "费率编号")
    private String rateNo;

    @TableField(value = "cost_rate_code", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "费率代码")
    private CostRateCodeEnum costRateCode;

    @TableField(value = "warehouse_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "cost_mode", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费模式")
    private CostModeEnum costMode;

    @TableField(value = "charge_scope", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费范围")
    private ChargeScopeEnum chargeScope;

    @TableField(value = "minimum_amount", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "最低收费金额")
    private BigDecimal minimumAmount;

    @TableField(value = "minimum_cycle", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "仓租保底周期")
    private MinimumCycleEnum minimumCycle;

    @TableField(value = "cost_basis", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费依据")
    private CostBasisEnum costBasis;

    @TableField(value = "cost_unit", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费单位代码")
    private String costUnit;

    @TableField(value = "price", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "单价")
    private BigDecimal price;

    @TableField(value = "currency_code", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "币别代码")
    private String currencyCode;

    @TableField(value = "sku_cost_type", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "适用商品计费分类")
    private String skuCostType;

    @TableField(value = "ie_tag", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "费用收支方向")
    private CostDirectionEnum ieTag;

    @TableField(value = "bonded", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "是否保税")
    private Boolean bonded;

    @TableField(value = "job_mode", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "作业方式代码")
    private JobModeEnum jobMode;

    @TableField(value = "business_nodes", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "适用业务节点编码数组")
    private String businessNodes;

    @TableField(value = "formula_code", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费公式处理器")
    private CostFormulaEnum formulaCode;

    @TableField(value = "formula_params", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费公式参数")
    private String formulaParams;

    @TableField(value = "effective_start_time", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "生效开始时间")
    private LocalDateTime effectiveStartTime;

    @TableField(value = "effective_end_time", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "生效结束时间")
    private LocalDateTime effectiveEndTime;

    @TableField(value = "audit_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "审核人主键")
    private String auditId;

    @TableField(value = "audit_time", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @TableField(value = "enabled", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "是否启用")
    private Boolean enabled;

    @TableField(value = "remark", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "备注")
    private String remark;
}
