package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.common.enums.CostRateCodeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "手工计费的合同费率")
public class BillManualOption {

    @Schema(description = "费率关系主键")
    private String costContractRateId;

    @Schema(description = "费率名称")
    private String rateName;

    @Schema(description = "收费项目")
    private CostRateCodeEnum costRateCode;

    @Schema(description = "计费依据")
    private CostBasisEnum costBasis;

    @Schema(description = "单位")
    private String costUnit;

    @Schema(description = "适用节点")
    private List<CostNodeEnum> nodes;
}
