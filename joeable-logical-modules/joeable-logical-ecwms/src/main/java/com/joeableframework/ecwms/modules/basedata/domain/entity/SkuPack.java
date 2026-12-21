package com.joeableframework.ecwms.modules.basedata.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "b_sku_pack")
@Schema(description = "商品包装")
public class SkuPack extends CrudEntity {

    @TableId(value = "sku_pack_id")
    @Schema(description = "商品包装主键")
    private String skuPackId;

    @TableField(value = "sku_id")
    @Schema(description = "商品主键")
    private String skuId;

    @TableField(value = "pack_id")
    @Schema(description = "包装主键")
    private String packId;

    @TableField(value = "pallet_desc")
    @Schema(description = "托盘描述")
    private String palletDesc;

    @TableField(value = "enabled")
    @Schema(description = "是否启用")
    private Boolean enabled;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
