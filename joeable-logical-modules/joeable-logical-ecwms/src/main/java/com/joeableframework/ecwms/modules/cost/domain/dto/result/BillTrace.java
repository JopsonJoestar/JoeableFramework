package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "费用快照和来源追溯")
public class BillTrace {

    @Schema(description = "明细主键")
    private String costItemId;

    @Schema(description = "业务依据")
    private String sourceJson;

    @Schema(description = "合同及费率关系")
    private String contractSnapshot;

    @Schema(description = "费率")
    private String costRateJson;

    @Schema(description = "阶梯区间")
    private String costRateRangeJson;

    @Schema(description = "命中区间")
    private String itemRateRangeJson;

    @Schema(description = "计价过程")
    private String calculationJson;
}
