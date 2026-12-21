package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.joeableframework.ecwms.common.enums.PackLevelEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "商品条码识别结果")
public class SkuScanResult {

    @Schema(description = "商品主键")
    private String skuId;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "商品代码")
    private String skuCode;

    @Schema(description = "数量单位代码")
    private String qtyUnit;

    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "扫描条码")
    private String barcode;

    @Schema(description = "对应包装层级")
    private PackLevelEnum packLevel;

    @Schema(description = "商品包装主键")
    private String skuPackId;

    @Schema(description = "包装主键")
    private String packId;

    @Schema(description = "包装名称")
    private String packName;

    @Schema(description = "折合主单位数量")
    private BigDecimal quantity;

    @Schema(description = "条码对应单位")
    private String unit;
}
