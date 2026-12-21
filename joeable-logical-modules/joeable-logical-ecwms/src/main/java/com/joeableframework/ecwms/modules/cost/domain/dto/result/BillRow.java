package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostStatusEnum;
import com.joeableframework.ecwms.common.enums.CostTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "费用对账单")
public class BillRow extends AuditResult {

    @Schema(description = "费用单主键")
    private String costId;

    @Schema(description = "费用单号")
    private String costNo;

    @Schema(description = "合同版本主键")
    private String costContractId;

    @Schema(description = "合同编号")
    private String contractNo;

    @Schema(description = "合同名称")
    private String contractName;

    @Schema(description = "合同版本")
    private Integer revisionNo;

    @Schema(description = "仓库")
    private String warehouseId;

    @Schema(description = "仓库名称")
    private String warehouseName;

    @Schema(description = "委托人")
    private String entrusterName;

    @Schema(description = "结算客户")
    private String costCustomerName;

    @Schema(description = "结算客户主键")
    private String costCustomerId;

    @Schema(description = "单据类型")
    private CostTypeEnum costType;

    @Schema(description = "原费用单")
    private String originalCostId;

    @Schema(description = "原费用单号")
    private String originalCostNo;

    @Schema(description = "方向")
    private CostDirectionEnum ieTag;

    @Schema(description = "结算状态")
    private CostStatusEnum costStatus;

    @Schema(description = "币别")
    private String currencyCode;

    @Schema(description = "金额精度")
    private Integer decimalPlaces;

    @Schema(description = "计费开始（含）")
    private LocalDateTime costStartTime;

    @Schema(description = "计费结束（不含）")
    private LocalDateTime costEndTime;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "收入金额")
    private BigDecimal incomeAmount;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "支出金额")
    private BigDecimal expenseAmount;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "调整金额")
    private BigDecimal adjustAmount;

    @Schema(description = "调整原因")
    private String adjustReason;

    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @Schema(description = "联系人")
    private String contactName;

    @Schema(description = "确认时间")
    private LocalDateTime confirmTime;

    @Schema(description = "乐观锁版本")
    private Long version;
}
