package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "费用单完整资料")
public class BillDetail {

    @Schema(description = "费用单")
    private BillRow bill;

    @Schema(description = "费用明细和历史版本")
    private List<BillItemRow> items;

    @Schema(description = "调整单")
    private List<BillRow> adjustments;

    @Schema(description = "对账处理记录")
    private List<BillRecord> records;
}
