package com.joeableframework.ecwms.modules.basedata.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.PackLevelEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "b_sku_barcode")
@Schema(description = "商品条码")
public class SkuBarcode extends CrudEntity {

    @TableId(value = "sku_barcode_id")
    @Schema(description = "商品条码主键")
    private String skuBarcodeId;

    @TableField(value = "entruster_id")
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "sku_id")
    @Schema(description = "商品主键")
    private String skuId;

    @TableField(value = "sku_pack_id")
    @Schema(description = "商品包装主键")
    private String skuPackId;

    @TableField(value = "barcode")
    @Schema(description = "扫描条码")
    private String barcode;

    @TableField(value = "pack_level")
    @Schema(description = "对应包装层级")
    private PackLevelEnum packLevel;

    @TableField(value = "enabled")
    @Schema(description = "是否启用")
    private Boolean enabled;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
