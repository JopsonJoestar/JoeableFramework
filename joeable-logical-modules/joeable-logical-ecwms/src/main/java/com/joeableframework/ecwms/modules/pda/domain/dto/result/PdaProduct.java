package com.joeableframework.ecwms.modules.pda.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "委托人可供当前仓作业的商品")
public class PdaProduct {

    @Schema(description = "商品主键")
    private String skuId;

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "规格")
    private String skuSpec;

    @Schema(description = "型号")
    private String skuModel;

    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "委托人名称")
    private String entrusterName;

    @Schema(description = "客户商品编码")
    private String customerSkuCode;

    @Schema(description = "数量单位")
    private String qtyUnit;

    @Schema(description = "包装及条码")
    private List<PdaPack> packs;
}
