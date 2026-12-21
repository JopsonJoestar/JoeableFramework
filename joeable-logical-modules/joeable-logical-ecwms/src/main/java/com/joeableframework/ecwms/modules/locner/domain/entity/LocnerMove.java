package com.joeableframework.ecwms.modules.locner.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.LocnerMoveStatusEnum;
import com.joeableframework.ecwms.common.enums.LocnerMoveTypeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_locner_move")
@Schema(description = "库存移仓表")
public class LocnerMove extends CrudEntity {

    @TableId(value = "locner_move_id")
    @Schema(description = "库存移仓主键")
    private String locnerMoveId;

    @TableField(value = "locner_move_no")
    @Schema(description = "移仓单号")
    private String locnerMoveNo;

    @TableField(value = "locner_move_type")
    @Schema(description = "库存移仓类型代码")
    private LocnerMoveTypeEnum locnerMoveType;

    @TableField(value = "locner_move_status")
    @Schema(description = "库存移仓状态")
    private LocnerMoveStatusEnum locnerMoveStatus;

    @TableField(value = "warehouse_id")
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "instant")
    @Schema(description = "即时移仓")
    private Boolean instant;

    @TableField(value = "cancel_reason")
    @Schema(description = "取消原因")
    private String cancelReason;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "entruster_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "shipper_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "货主主键")
    private String shipperId;

    @TableField(value = "supplier_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "供应商主键")
    private String supplierId;

    @TableField(value = "plan_piece", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计划件数")
    private BigDecimal planPiece;

    @TableField(value = "plan_qty", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计划数量")
    private BigDecimal planQty;

    @TableField(value = "plan_volume", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计划体积")
    private BigDecimal planVolume;

    @TableField(value = "plan_net_weight", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计划净重")
    private BigDecimal planNetWeight;

    @TableField(value = "plan_gross_weight", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计划毛重")
    private BigDecimal planGrossWeight;

    @TableField(value = "move_piece", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "实移件数")
    private BigDecimal movePiece;

    @TableField(value = "move_qty", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "实移数量")
    private BigDecimal moveQty;

    @TableField(value = "move_volume", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "实移体积")
    private BigDecimal moveVolume;

    @TableField(value = "move_net_weight", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "实移净重")
    private BigDecimal moveNetWeight;

    @TableField(value = "move_gross_weight", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "实移毛重")
    private BigDecimal moveGrossWeight;

    @TableField(value = "piece_unit", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "件数单位代码")
    private String pieceUnit;

    @TableField(value = "qty_unit", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "数量单位代码")
    private String qtyUnit;

    @TableField(value = "volume_unit", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "体积单位代码")
    private String volumeUnit;

    @TableField(value = "weight_unit", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "重量单位代码")
    private String weightUnit;

    @TableField(value = "audit_id")
    @Schema(description = "审核人主键")
    private String auditId;

    @TableField(value = "audit_time")
    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @TableField(value = "remark", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "备注")
    private String remark;
}
