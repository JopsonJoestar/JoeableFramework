package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import com.joeableframework.ecwms.common.enums.CostTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "单份合同出单结果")
public class CalculateResult {

    @Schema(description = "合同版本主键")
    private String costContractId;

    @Schema(description = "费用单主键")
    private String costId;

    @Schema(description = "费用单号")
    private String costNo;

    @Schema(description = "单据类型")
    private CostTypeEnum costType;

    @Schema(description = "已存在相同核算结果")
    private Boolean existing;

    @Schema(description = "核算错误")
    private String error;
}
