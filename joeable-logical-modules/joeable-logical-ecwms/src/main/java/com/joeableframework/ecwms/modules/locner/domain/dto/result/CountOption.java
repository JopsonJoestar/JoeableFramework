package com.joeableframework.ecwms.modules.locner.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "账外商品盘盈选项")
public class CountOption {

    @Schema(description = "商品主键")
    private String skuId;

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "包装主键")
    private String packId;

    @Schema(description = "包装名称")
    private String packName;

    @Schema(description = "货主主键")
    private String shipperId;

    @Schema(description = "货主名称")
    private String shipperName;

    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "主单位")
    private String qtyUnit;
}
