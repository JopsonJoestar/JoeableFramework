package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "完整费用试算依据")
public class CalculateLine {

    @Schema(description = "费用明细")
    private BillItemRow item;

    @Schema(description = "价格及业务依据")
    private BillTrace trace;
}
