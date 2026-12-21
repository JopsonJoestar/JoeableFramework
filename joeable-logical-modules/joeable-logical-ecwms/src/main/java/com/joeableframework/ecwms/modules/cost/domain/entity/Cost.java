package com.joeableframework.ecwms.modules.cost.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostStatusEnum;
import com.joeableframework.ecwms.common.enums.CostTypeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "f_cost")
@Schema(description = "费用表")
public class Cost extends CrudEntity {

    @TableId(value = "cost_id")
    @Schema(description = "费用主键")
    private String costId;

    @TableField(value = "cost_type", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "费用单类型")
    private CostTypeEnum costType;

    @TableField(value = "cost_status", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "费用单状态")
    private CostStatusEnum costStatus;

    @TableField(value = "ie_tag", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "收支方向")
    private CostDirectionEnum ieTag;

    @TableField(value = "original_cost_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "原费用单主键")
    private String originalCostId;

    @TableField(value = "event_key", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "生成执行键")
    private String eventKey;

    @TableField(value = "request_hash", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "生成请求摘要")
    private String requestHash;

    @TableField(value = "calculation_hash", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "确认核算摘要")
    private String calculationHash;

    @TableField(value = "cost_no", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "费用单号")
    private String costNo;

    @TableField(value = "cost_contract_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费合同主键")
    private String costContractId;

    @TableField(value = "warehouse_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "entruster_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "cost_customer_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "费用关系人主键")
    private String costCustomerId;

    @TableField(value = "cost_customer_name", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "结算客户名称快照")
    private String costCustomerName;

    @TableField(value = "currency_code", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "币别代码")
    private String currencyCode;

    @TableField(value = "decimal_places", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "结算金额小数位快照")
    private Integer decimalPlaces;

    @TableField(value = "cost_start_time", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "区间计费开始时间")
    private LocalDateTime costStartTime;

    @TableField(value = "cost_end_time", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "区间计费结束时间")
    private LocalDateTime costEndTime;

    @TableField(value = "income_amount", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "收入金额")
    private BigDecimal incomeAmount;

    @TableField(value = "adjust_reason", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "调整原因")
    private String adjustReason;

    @TableField(value = "adjust_amount", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "差额调整金额")
    private BigDecimal adjustAmount;

    @TableField(value = "reconcile_json", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "对账处理历史")
    private String reconcileJson;

    @TableField(value = "contact_name", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "客户联系人")
    private String contactName;

    @TableField(value = "confirm_time", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "客户确认时间")
    private LocalDateTime confirmTime;

    @TableField(value = "confirm_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "登记确认人主键")
    private String confirmId;

    @TableField(value = "expense_amount", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "支出金额")
    private BigDecimal expenseAmount;

    @TableField(value = "audit_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "审核人主键")
    private String auditId;

    @TableField(value = "audit_time", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @TableField(value = "remark", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "备注")
    private String remark;
}
