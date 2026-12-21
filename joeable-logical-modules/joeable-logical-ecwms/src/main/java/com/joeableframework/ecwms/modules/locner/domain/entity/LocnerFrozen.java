package com.joeableframework.ecwms.modules.locner.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.LocnerFrozenStatusEnum;
import com.joeableframework.ecwms.common.enums.LocnerFrozenTypeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_locner_frozen")
@Schema(description = "库存冻结表")
public class LocnerFrozen extends CrudEntity {

    @TableId(value = "locner_frozen_id")
    @Schema(description = "库存冻结主键")
    private String locnerFrozenId;

    @TableField(value = "locner_frozen_no")
    @Schema(description = "冻结单号")
    private String locnerFrozenNo;

    @TableField(value = "locner_frozen_type")
    @Schema(description = "库存冻结类型代码")
    private LocnerFrozenTypeEnum locnerFrozenType;

    @TableField(value = "locner_frozen_status")
    @Schema(description = "库存冻结状态")
    private LocnerFrozenStatusEnum locnerFrozenStatus;

    @TableField(value = "warehouse_id")
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "locner_count_id")
    @Schema(description = "专属盘点单主键")
    private String locnerCountId;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "entruster_id")
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "shipper_id")
    @Schema(description = "货主主键")
    private String shipperId;

    @TableField(value = "supplier_id")
    @Schema(description = "供应商主键")
    private String supplierId;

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

    @TableField(value = "audit_id")
    @Schema(description = "审核人主键")
    private String auditId;

    @TableField(value = "audit_time")
    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
