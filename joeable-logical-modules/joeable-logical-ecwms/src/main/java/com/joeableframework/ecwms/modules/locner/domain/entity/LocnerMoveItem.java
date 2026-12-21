package com.joeableframework.ecwms.modules.locner.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.LocnerMoveStatusEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_locner_move_item")
@Schema(description = "库存移仓明细表")
public class LocnerMoveItem extends CrudEntity {

    @TableId(value = "locner_move_item_id")
    @Schema(description = "库存移仓明细主键")
    private String locnerMoveItemId;

    @TableField(value = "locner_move_id")
    @Schema(description = "库存移仓主键")
    private String locnerMoveId;

    @TableField(value = "locner_move_status")
    @Schema(description = "库存移仓状态")
    private LocnerMoveStatusEnum locnerMoveStatus;

    @TableField(value = "stock_item_id")
    @Schema(description = "来源库存明细主键")
    private String stockItemId;

    @TableField(value = "source_ware_bin_id")
    @Schema(description = "来源库位主键")
    private String sourceWareBinId;

    @TableField(value = "source_ware_bin_code")
    @Schema(description = "来源库位代码")
    private String sourceWareBinCode;

    @TableField(value = "target_ware_bin_id")
    @Schema(description = "目标库位主键")
    private String targetWareBinId;

    @TableField(value = "target_ware_bin_code")
    @Schema(description = "目标库位代码")
    private String targetWareBinCode;

    @TableField(value = "source_pallet_no")
    @Schema(description = "来源托盘号")
    private String sourcePalletNo;

    @TableField(value = "target_pallet_no")
    @Schema(description = "目标托盘号")
    private String targetPalletNo;

    @TableField(value = "plan_piece")
    @Schema(description = "计划件数")
    private BigDecimal planPiece;

    @TableField(value = "plan_qty")
    @Schema(description = "计划数量")
    private BigDecimal planQty;

    @TableField(value = "plan_volume")
    @Schema(description = "计划体积")
    private BigDecimal planVolume;

    @TableField(value = "plan_net_weight")
    @Schema(description = "计划净重")
    private BigDecimal planNetWeight;

    @TableField(value = "plan_gross_weight")
    @Schema(description = "计划毛重")
    private BigDecimal planGrossWeight;

    @TableField(value = "move_piece")
    @Schema(description = "累计移仓件数")
    private BigDecimal movePiece;

    @TableField(value = "move_qty")
    @Schema(description = "累计移仓数量")
    private BigDecimal moveQty;

    @TableField(value = "move_volume")
    @Schema(description = "累计移仓体积")
    private BigDecimal moveVolume;

    @TableField(value = "move_net_weight")
    @Schema(description = "累计移仓净重")
    private BigDecimal moveNetWeight;

    @TableField(value = "move_gross_weight")
    @Schema(description = "累计移仓毛重")
    private BigDecimal moveGrossWeight;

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

    @TableField(value = "move_id")
    @Schema(description = "最近一次移仓执行人主键")
    private String moveId;

    @TableField(value = "move_time")
    @Schema(description = "最近一次移仓执行时间")
    private LocalDateTime moveTime;

    @TableField(value = "item_ext_json")
    @Schema(description = "明细扩展JSON")
    private String itemExtJson;

    @TableField(value = "plan_area")
    @Schema(description = "计划面积")
    private BigDecimal planArea;

    @TableField(value = "move_area")
    @Schema(description = "累计移仓面积")
    private BigDecimal moveArea;

    @TableField(value = "area_unit")
    @Schema(description = "面积单位代码")
    private String areaUnit;

    @TableField(value = "cancel_qty")
    @Schema(description = "取消未执行数量")
    private BigDecimal cancelQty;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
