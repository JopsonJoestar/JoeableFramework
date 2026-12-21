package com.joeableframework.ecwms.modules.basedata.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@TableName(value = "b_pack")
@Schema(description = "包装")
public class Pack extends CrudEntity {

    @TableId(value = "pack_id")
    @Schema(description = "包装主键")
    private String packId;

    @TableField(value = "pack_name")
    @Schema(description = "包装名称")
    private String packName;

    @TableField(value = "main_unit")
    @Schema(description = "主单位")
    private String mainUnit;

    @TableField(value = "inner_qty")
    @Schema(description = "每内包装折合主单位数量")
    private BigDecimal innerQty;

    @TableField(value = "inner_unit")
    @Schema(description = "内包装单位")
    private String innerUnit;

    @TableField(value = "outer_qty")
    @Schema(description = "每外包装折合主单位数量")
    private BigDecimal outerQty;

    @TableField(value = "outer_unit")
    @Schema(description = "外包装单位")
    private String outerUnit;

    @TableField(value = "pallet_qty")
    @Schema(description = "每托盘折合主单位数量")
    private BigDecimal palletQty;

    @TableField(value = "pallet_unit")
    @Schema(description = "托盘单位")
    private String palletUnit;

    @TableField(value = "enabled")
    @Schema(description = "是否启用")
    private Boolean enabled;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
