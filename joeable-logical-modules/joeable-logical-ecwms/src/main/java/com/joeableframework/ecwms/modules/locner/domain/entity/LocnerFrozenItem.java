package com.joeableframework.ecwms.modules.locner.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.LocnerFrozenStatusEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_locner_frozen_item")
@Schema(description = "库存冻结明细表")
public class LocnerFrozenItem extends CrudEntity {

    @TableId(value = "locner_frozen_item_id")
    @Schema(description = "库存冻结明细主键")
    private String locnerFrozenItemId;

    @TableField(value = "locner_frozen_id")
    @Schema(description = "库存冻结主键")
    private String locnerFrozenId;

    @TableField(value = "locner_frozen_status")
    @Schema(description = "库存冻结状态")
    private LocnerFrozenStatusEnum locnerFrozenStatus;

    @TableField(value = "stock_item_id")
    @Schema(description = "库存明细主键")
    private String stockItemId;

    @TableField(value = "ware_bin_id")
    @Schema(description = "库位主键")
    private String wareBinId;

    @TableField(value = "ware_bin_code")
    @Schema(description = "库位代码")
    private String wareBinCode;

    @TableField(value = "pallet_no")
    @Schema(description = "托盘号")
    private String palletNo;

    @TableField(value = "frozen_piece")
    @Schema(description = "原始冻结件数")
    private BigDecimal frozenPiece;

    @TableField(value = "frozen_qty")
    @Schema(description = "原始冻结数量")
    private BigDecimal frozenQty;

    @TableField(value = "frozen_volume")
    @Schema(description = "原始冻结体积")
    private BigDecimal frozenVolume;

    @TableField(value = "frozen_net_weight")
    @Schema(description = "原始冻结净重")
    private BigDecimal frozenNetWeight;

    @TableField(value = "frozen_gross_weight")
    @Schema(description = "原始冻结毛重")
    private BigDecimal frozenGrossWeight;

    @TableField(value = "unfrozen_qty")
    @Schema(description = "累计解冻数量")
    private BigDecimal unfrozenQty;

    @TableField(value = "piece_unit")
    @Schema(description = "件数单位代码")
    private String pieceUnit;

    @TableField(value = "qty_unit")
    @Schema(description = "数量单位代码")
    private String qtyUnit;

    @TableField(value = "volume_unit")
    @Schema(description = "体积单位代码")
    private String volumeUnit;

    @TableField(value = "weight_unit")
    @Schema(description = "重量单位代码")
    private String weightUnit;

    @TableField(value = "frozen_id")
    @Schema(description = "冻结人主键")
    private String frozenId;

    @TableField(value = "frozen_time")
    @Schema(description = "冻结时间")
    private LocalDateTime frozenTime;

    @TableField(value = "unfrozen_id")
    @Schema(description = "最近解冻人主键")
    private String unfrozenId;

    @TableField(value = "unfrozen_time")
    @Schema(description = "最近解冻时间")
    private LocalDateTime unfrozenTime;

    @TableField(value = "item_ext_json")
    @Schema(description = "明细扩展JSON")
    private String itemExtJson;

    @TableField(value = "unfrozen_reason")
    @Schema(description = "最近解冻原因")
    private String unfrozenReason;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
