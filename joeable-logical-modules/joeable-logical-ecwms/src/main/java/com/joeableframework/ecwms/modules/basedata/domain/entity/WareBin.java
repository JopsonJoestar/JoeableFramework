package com.joeableframework.ecwms.modules.basedata.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.WareBinTypeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@TableName(value = "b_ware_bin")
@Schema(description = "库位")
public class WareBin extends CrudEntity {

    @TableId(value = "ware_bin_id")
    @Schema(description = "库位主键")
    private String wareBinId;

    @TableField(value = "warehouse_id")
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "ware_zone_id")
    @Schema(description = "库区主键")
    private String wareZoneId;

    @TableField(value = "ware_bin_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "库位代码")
    private String wareBinCode;

    @TableField(value = "ware_bin_name")
    @Schema(description = "库位名称")
    private String wareBinName;

    @TableField(value = "ware_bin_barcode")
    @Schema(description = "库位条码")
    private String wareBinBarcode;

    @TableField(value = "ware_bin_type")
    @Schema(description = "库位类型代码")
    private WareBinTypeEnum wareBinType;

    @TableField(value = "ware_bin_length")
    @Schema(description = "库位长度")
    private BigDecimal wareBinLength;

    @TableField(value = "ware_bin_width")
    @Schema(description = "库位宽度")
    private BigDecimal wareBinWidth;

    @TableField(value = "ware_bin_height")
    @Schema(description = "库位高度")
    private BigDecimal wareBinHeight;

    @TableField(value = "max_qty")
    @Schema(description = "最大数量")
    private BigDecimal maxQty;

    @TableField(value = "max_volume")
    @Schema(description = "最大体积")
    private BigDecimal maxVolume;

    @TableField(value = "max_area")
    @Schema(description = "最大面积")
    private BigDecimal maxArea;

    @TableField(value = "max_weight")
    @Schema(description = "库位最大毛重")
    private BigDecimal maxWeight;

    @TableField(value = "max_pallet_qty")
    @Schema(description = "最大托盘数量")
    private BigDecimal maxPalletQty;

    @TableField(value = "qty_unit")
    @Schema(description = "数量单位代码")
    private String qtyUnit;

    @TableField(value = "volume_unit")
    @Schema(description = "体积单位代码")
    private String volumeUnit;

    @TableField(value = "area_unit")
    @Schema(description = "面积单位")
    private String areaUnit;

    @TableField(value = "weight_unit")
    @Schema(description = "重量单位代码")
    private String weightUnit;

    @TableField(value = "size_unit")
    @Schema(description = "尺寸单位")
    private String sizeUnit;

    @TableField(value = "ware_bin_row")
    @Schema(description = "库位行")
    private Integer wareBinRow;

    @TableField(value = "ware_bin_column")
    @Schema(description = "库位列")
    private Integer wareBinColumn;

    @TableField(value = "ware_bin_layer")
    @Schema(description = "库位层")
    private Integer wareBinLayer;

    @TableField(value = "pick_order")
    @Schema(description = "拣货顺序")
    private Integer pickOrder;

    @TableField(value = "put_order")
    @Schema(description = "上架顺序")
    private Integer putOrder;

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
