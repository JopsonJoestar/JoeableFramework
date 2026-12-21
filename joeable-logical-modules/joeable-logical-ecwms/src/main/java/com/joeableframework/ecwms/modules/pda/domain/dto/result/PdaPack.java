package com.joeableframework.ecwms.modules.pda.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "包装换算与对应条码")
public class PdaPack {

    @Schema(description = "商品主键")
    private String skuId;

    @Schema(description = "包装主键")
    private String packId;

    @Schema(description = "包装名称")
    private String packName;

    @Schema(description = "层级")
    private String packLevel;

    @Schema(description = "条码")
    private String barcode;

    @Schema(description = "折合主单位数量")
    private BigDecimal ratio;

    @Schema(description = "层级计量单位")
    private String unit;
}
