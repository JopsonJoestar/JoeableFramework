package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "商品包装快照")
public class SkuPackSnapshot {

    @Schema(description = "包装主键")
    private String packId;

    @Schema(description = "包装名称")
    private String packName;

    @Schema(description = "主单位")
    private String mainUnit;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "每内包装折合主单位数量")
    private BigDecimal innerQty;

    @Schema(description = "内包装单位")
    private String innerUnit;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "每外包装折合主单位数量")
    private BigDecimal outerQty;

    @Schema(description = "外包装单位")
    private String outerUnit;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "每托盘折合主单位数量")
    private BigDecimal palletQty;

    @Schema(description = "托盘单位")
    private String palletUnit;
}
