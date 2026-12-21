package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@Schema(description = "商品与可用包装资料")
public class SkuCatalogDetail {

    @Schema(description = "商品主键")
    private String skuId;

    @Schema(description = "商品代码")
    private String skuCode;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "商品规格")
    private String skuSpec;

    @Schema(description = "商品型号")
    private String skuModel;

    @Schema(description = "客户商品代码")
    private String customerSkuCode;

    @Schema(description = "HS编码")
    private String hsCode;

    @Schema(description = "海关备案号")
    private String customsRecordNo;

    @Schema(description = "默认原产国代码")
    private String countryCode;

    @Schema(description = "数量单位代码")
    private String qtyUnit;

    @Schema(description = "体积单位代码")
    private String volumeUnit;

    @Schema(description = "重量单位代码")
    private String weightUnit;

    @Schema(description = "默认包装主键")
    private String packId;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "换算面积")
    private BigDecimal convertedArea;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "换算体积")
    private BigDecimal convertedVolume;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "换算毛重")
    private BigDecimal convertedGrossWeight;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "换算净重")
    private BigDecimal convertedNetWeight;

    @Schema(description = "该商品启用的包装")
    private List<SkuPackSnapshot> packs;
}
