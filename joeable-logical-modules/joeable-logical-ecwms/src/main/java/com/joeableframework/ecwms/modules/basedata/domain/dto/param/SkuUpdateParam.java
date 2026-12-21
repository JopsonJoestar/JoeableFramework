package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.ecwms.common.enums.ExpiryTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@Schema(description = "修改商品")
public class SkuUpdateParam {

    @Schema(description = "商品主键")
    @NotBlank
    @Size(max = 32)
    private String skuId;

    @Schema(description = "乐观锁版本号")
    @NotNull
    private Long version;

    @Schema(description = "委托人主键")
    @NotBlank
    @Size(max = 32)
    private String entrusterId;

    @Schema(description = "商品代码")
    @NotBlank
    @Size(max = 100)
    private String skuCode;

    @Schema(description = "客户商品代码")
    @Size(max = 100)
    private String customerSkuCode;

    @Schema(description = "助记码")
    @Size(max = 255)
    private String helpCode;

    @Schema(description = "商品名称")
    @NotBlank
    @Size(max = 255)
    private String skuName;

    @Schema(description = "商品英文名称")
    @Size(max = 255)
    private String skuNameEn;

    @Schema(description = "商品规格")
    @Size(max = 255)
    private String skuSpec;

    @Schema(description = "商品型号")
    @Size(max = 255)
    private String skuModel;

    @Schema(description = "是否赠品")
    @NotNull
    private Boolean gift;

    @Schema(description = "默认原产国代码")
    @Size(max = 3)
    private String countryCode;

    @Schema(description = "HS编码")
    @Size(max = 20)
    private String hsCode;

    @Schema(description = "品牌名称")
    @Size(max = 100)
    private String brandName;

    @Schema(description = "海关备案号")
    @Size(max = 100)
    private String customsRecordNo;

    @Schema(description = "默认包装主键")
    @NotBlank
    @Size(max = 32)
    private String packId;

    @Schema(description = "商品计费分类标识")
    @Size(max = 30)
    private String skuCostType;

    @Schema(description = "数量单位代码")
    @NotBlank
    @Size(max = 3)
    private String qtyUnit;

    @Schema(description = "面积单位")
    @Size(max = 3)
    private String areaUnit;

    @Schema(description = "体积单位代码")
    @Size(max = 3)
    private String volumeUnit;

    @Schema(description = "尺寸单位")
    @Size(max = 3)
    private String sizeUnit;

    @Schema(description = "重量单位代码")
    @Size(max = 3)
    private String weightUnit;

    @Schema(description = "商品长度")
    @Digits(integer = 12, fraction = 6)
    @PositiveOrZero
    private BigDecimal skuLength;

    @Schema(description = "商品宽度")
    @Digits(integer = 12, fraction = 6)
    @PositiveOrZero
    private BigDecimal skuWidth;

    @Schema(description = "商品高度")
    @Digits(integer = 12, fraction = 6)
    @PositiveOrZero
    private BigDecimal skuHeight;

    @Schema(description = "换算面积")
    @Digits(integer = 12, fraction = 6)
    @PositiveOrZero
    private BigDecimal convertedArea;

    @Schema(description = "换算体积")
    @Digits(integer = 12, fraction = 6)
    @PositiveOrZero
    private BigDecimal convertedVolume;

    @Schema(description = "换算净重")
    @Digits(integer = 12, fraction = 6)
    @PositiveOrZero
    private BigDecimal convertedNetWeight;

    @Schema(description = "换算毛重")
    @Digits(integer = 12, fraction = 6)
    @PositiveOrZero
    private BigDecimal convertedGrossWeight;

    @Schema(description = "最大库存数量")
    @Digits(integer = 12, fraction = 6)
    @PositiveOrZero
    private BigDecimal maxStock;

    @Schema(description = "最小库存数量")
    @Digits(integer = 12, fraction = 6)
    @PositiveOrZero
    private BigDecimal minStock;

    @Schema(description = "有效期类型代码")
    private ExpiryTypeEnum expiryType;

    @Schema(description = "有效期天数")
    @Positive
    private Integer expiryDays;

    @Schema(description = "有效期预警天数")
    @PositiveOrZero
    private Integer expiryWarningDays;

    @Schema(description = "备注")
    @Size(max = 500)
    private String remark;

    @Schema(description = "商品自定义属性")
    private Map<String, Object> skuExtJson;

    @Schema(description = "完整商品包装明细")
    @NotEmpty
    private List<@Valid @NotNull SkuPackParam> packs;

    @Schema(description = "完整商品条码明细")
    @NotNull
    private List<@Valid @NotNull SkuBarcodeParam> barcodes;
}
