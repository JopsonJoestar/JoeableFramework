package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.ExpiryTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@Schema(description = "商品详情")
public class SkuDetail extends AuditResult {

    @Schema(description = "商品主键")
    private String skuId;

    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "商品代码")
    private String skuCode;

    @Schema(description = "客户商品代码")
    private String customerSkuCode;

    @Schema(description = "助记码")
    private String helpCode;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "商品英文名称")
    private String skuNameEn;

    @Schema(description = "商品规格")
    private String skuSpec;

    @Schema(description = "商品型号")
    private String skuModel;

    @Schema(description = "是否赠品")
    private Boolean gift;

    @Schema(description = "默认原产国代码")
    private String countryCode;

    @Schema(description = "HS编码")
    private String hsCode;

    @Schema(description = "品牌名称")
    private String brandName;

    @Schema(description = "海关备案号")
    private String customsRecordNo;

    @Schema(description = "默认包装主键")
    private String packId;

    @Schema(description = "商品计费分类标识")
    private String skuCostType;

    @Schema(description = "数量单位代码")
    private String qtyUnit;

    @Schema(description = "面积单位")
    private String areaUnit;

    @Schema(description = "体积单位代码")
    private String volumeUnit;

    @Schema(description = "尺寸单位")
    private String sizeUnit;

    @Schema(description = "重量单位代码")
    private String weightUnit;

    @Schema(description = "商品长度")
    private BigDecimal skuLength;

    @Schema(description = "商品宽度")
    private BigDecimal skuWidth;

    @Schema(description = "商品高度")
    private BigDecimal skuHeight;

    @Schema(description = "换算面积")
    private BigDecimal convertedArea;

    @Schema(description = "换算体积")
    private BigDecimal convertedVolume;

    @Schema(description = "换算净重")
    private BigDecimal convertedNetWeight;

    @Schema(description = "换算毛重")
    private BigDecimal convertedGrossWeight;

    @Schema(description = "最大库存数量")
    private BigDecimal maxStock;

    @Schema(description = "最小库存数量")
    private BigDecimal minStock;

    @Schema(description = "有效期类型代码")
    private ExpiryTypeEnum expiryType;

    @Schema(description = "有效期天数")
    private Integer expiryDays;

    @Schema(description = "有效期预警天数")
    private Integer expiryWarningDays;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "乐观锁版本号")
    private Long version;

    @Schema(description = "委托人名称")
    private String entrusterName;

    @Schema(description = "商品自定义属性")
    private Map<String, Object> skuExtJson;

    @Schema(description = "默认包装名称")
    private String packName;

    @Schema(description = "商品包装明细")
    private List<SkuPackRow> packs;

    @Schema(description = "商品条码明细")
    private List<SkuBarcodeRow> barcodes;
}
