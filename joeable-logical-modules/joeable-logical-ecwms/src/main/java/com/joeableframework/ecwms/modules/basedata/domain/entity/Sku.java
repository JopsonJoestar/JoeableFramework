package com.joeableframework.ecwms.modules.basedata.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.ExpiryTypeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@TableName(value = "b_sku")
@Schema(description = "商品")
public class Sku extends CrudEntity {

    @TableId(value = "sku_id")
    @Schema(description = "商品主键")
    private String skuId;

    @TableField(value = "entruster_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "sku_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "商品代码")
    private String skuCode;

    @TableField(value = "customer_sku_code")
    @Schema(description = "客户商品代码")
    private String customerSkuCode;

    @TableField(value = "help_code")
    @Schema(description = "助记码")
    private String helpCode;

    @TableField(value = "sku_name")
    @Schema(description = "商品名称")
    private String skuName;

    @TableField(value = "sku_name_en")
    @Schema(description = "商品英文名称")
    private String skuNameEn;

    @TableField(value = "sku_spec")
    @Schema(description = "商品规格")
    private String skuSpec;

    @TableField(value = "sku_model")
    @Schema(description = "商品型号")
    private String skuModel;

    @TableField(value = "gift")
    @Schema(description = "是否赠品")
    private Boolean gift;

    @TableField(value = "country_code")
    @Schema(description = "默认原产国代码")
    private String countryCode;

    @TableField(value = "hs_code")
    @Schema(description = "HS编码")
    private String hsCode;

    @TableField(value = "brand_name")
    @Schema(description = "品牌名称")
    private String brandName;

    @TableField(value = "customs_record_no")
    @Schema(description = "海关备案号")
    private String customsRecordNo;

    @TableField(value = "pack_id")
    @Schema(description = "默认包装主键")
    private String packId;

    @TableField(value = "sku_cost_type")
    @Schema(description = "商品计费分类标识")
    private String skuCostType;

    @TableField(value = "qty_unit")
    @Schema(description = "数量单位代码")
    private String qtyUnit;

    @TableField(value = "area_unit")
    @Schema(description = "面积单位")
    private String areaUnit;

    @TableField(value = "volume_unit")
    @Schema(description = "体积单位代码")
    private String volumeUnit;

    @TableField(value = "size_unit")
    @Schema(description = "尺寸单位")
    private String sizeUnit;

    @TableField(value = "weight_unit")
    @Schema(description = "重量单位代码")
    private String weightUnit;

    @TableField(value = "sku_length")
    @Schema(description = "商品长度")
    private BigDecimal skuLength;

    @TableField(value = "sku_width")
    @Schema(description = "商品宽度")
    private BigDecimal skuWidth;

    @TableField(value = "sku_height")
    @Schema(description = "商品高度")
    private BigDecimal skuHeight;

    @TableField(value = "converted_area")
    @Schema(description = "换算面积")
    private BigDecimal convertedArea;

    @TableField(value = "converted_volume")
    @Schema(description = "换算体积")
    private BigDecimal convertedVolume;

    @TableField(value = "converted_net_weight")
    @Schema(description = "换算净重")
    private BigDecimal convertedNetWeight;

    @TableField(value = "converted_gross_weight")
    @Schema(description = "换算毛重")
    private BigDecimal convertedGrossWeight;

    @TableField(value = "max_stock")
    @Schema(description = "最大库存数量")
    private BigDecimal maxStock;

    @TableField(value = "min_stock")
    @Schema(description = "最小库存数量")
    private BigDecimal minStock;

    @TableField(value = "expiry_type")
    @Schema(description = "有效期类型代码")
    private ExpiryTypeEnum expiryType;

    @TableField(value = "expiry_days")
    @Schema(description = "有效期天数")
    private Integer expiryDays;

    @TableField(value = "expiry_warning_days")
    @Schema(description = "有效期预警天数")
    private Integer expiryWarningDays;

    @TableField(value = "sku_ext_json")
    @Schema(description = "商品扩展JSON")
    private String skuExtJson;

    @TableField(value = "sys_org_code")
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "enabled")
    @Schema(description = "是否启用")
    private Boolean enabled;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
