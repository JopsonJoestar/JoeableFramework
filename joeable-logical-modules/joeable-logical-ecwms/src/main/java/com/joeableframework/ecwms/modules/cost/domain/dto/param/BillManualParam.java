package com.joeableframework.ecwms.modules.cost.domain.dto.param;

import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.common.enums.CostJobTypeEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.common.enums.CostRateCodeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Schema(description = "手工补录服务费用")
public class BillManualParam {

    @Schema(description = "仓库主键")
    @NotBlank @Size(max = 32)
    private String warehouseId;

    @Schema(description = "合同版本主键")
    @NotBlank @Size(max = 32)
    private String costContractId;

    @Schema(description = "业务执行标识")
    @NotBlank @Size(max = 80)
    private String eventKey;

    @Schema(description = "已有暂存单主键")
    @Size(max = 32)
    private String costId;

    @Schema(description = "暂存单版本")
    private Long version;

    @Schema(description = "实际业务日期")
    @NotNull
    private LocalDate date;

    @Schema(description = "合同费率关系主键")
    @Size(max = 32)
    private String costContractRateId;

    @Schema(description = "收费项目")
    @NotNull
    private CostRateCodeEnum costRateCode;

    @Schema(description = "服务节点")
    @NotNull
    private CostNodeEnum businessNode;

    @Schema(description = "计量依据")
    @NotNull
    private CostBasisEnum costBasis;

    @Schema(description = "计费值")
    @NotNull @Positive @Digits(integer = 12, fraction = 6)
    private BigDecimal costValue;

    @Schema(description = "授权约定金额")
    @PositiveOrZero @Digits(integer = 14, fraction = 6)
    private BigDecimal amount;

    @Schema(description = "作业类型")
    private CostJobTypeEnum locJobType;

    @Schema(description = "对应作业单号")
    @Size(max = 80)
    private String locJobNo;

    @Schema(description = "服务商主键")
    @Size(max = 32)
    private String providerId;

    @Schema(description = "业务依据")
    @NotBlank @Size(max = 500)
    private String remark;

    @Schema(description = "手工补录原因")
    @NotBlank @Size(max = 255)
    private String manualReason;
}
