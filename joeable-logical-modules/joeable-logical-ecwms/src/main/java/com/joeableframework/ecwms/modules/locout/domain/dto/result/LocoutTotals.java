package com.joeableframework.ecwms.modules.locout.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "按单位统计的单据进度")
public class LocoutTotals {

    @Schema(description = "数量单位")
    private String unit;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "订单数量")
    private BigDecimal orderQty;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "任务数量")
    private BigDecimal taskQty;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "可下达数量")
    private BigDecimal availableQty;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已分配数量")
    private BigDecimal planQty;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已拣货数量")
    private BigDecimal pickQty;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已复核数量")
    private BigDecimal reviewQty;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已装车数量")
    private BigDecimal loadQty;
}
