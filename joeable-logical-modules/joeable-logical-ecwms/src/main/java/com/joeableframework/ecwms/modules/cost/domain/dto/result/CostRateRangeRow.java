package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

@Getter
@Setter
@Schema(description = "费率阶梯明细")
public class CostRateRangeRow {

    @Schema(description = "区间下限（含）")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal rangeStart;

    @Schema(description = "区间上限（不含）")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal rangeEnd;

    @Schema(description = "区间单价")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal price;

    @Schema(description = "备注")
    private String remark;
}
