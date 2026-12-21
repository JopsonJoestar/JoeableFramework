package com.joeableframework.ecwms.modules.locout.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_locout_job_pick_item")
@Schema(description = "出库作业拣货明细表")
public class LocoutJobPickItem extends CrudEntity {

    @TableId(value = "locout_job_pick_item_id")
    @Schema(description = "出库作业拣货明细主键")
    private String locoutJobPickItemId;

    @TableField(value = "locout_job_id")
    @Schema(description = "出库作业单主键")
    private String locoutJobId;

    @TableField(value = "locout_job_task_item_id")
    @Schema(description = "出库作业任务明细主键")
    private String locoutJobTaskItemId;

    @TableField(value = "locout_status")
    @Schema(description = "出库状态")
    private LocoutStatusEnum locoutStatus;

    @TableField(value = "pick_rule_id")
    @Schema(description = "拣货规则主键")
    private String pickRuleId;

    @TableField(value = "rule_snapshot")
    @Schema(description = "分配策略及命中条件快照")
    private String ruleSnapshot;

    @TableField(value = "stock_item_id")
    @Schema(description = "来源库存明细主键")
    private String stockItemId;

    @TableField(value = "source_stock_used_id")
    @Schema(description = "来源占用主键")
    private String sourceStockUsedId;

    @TableField(value = "ware_bin_id")
    @Schema(description = "来源库位主键")
    private String wareBinId;

    @TableField(value = "ware_bin_code")
    @Schema(description = "来源库位编码")
    private String wareBinCode;

    @TableField(value = "target_stock_item_id")
    @Schema(description = "目标库存明细主键")
    private String targetStockItemId;

    @TableField(value = "target_stock_used_id")
    @Schema(description = "目标占用主键")
    private String targetStockUsedId;

    @TableField(value = "target_ware_bin_id")
    @Schema(description = "目标复核库位主键")
    private String targetWareBinId;

    @TableField(value = "target_ware_bin_code")
    @Schema(description = "目标复核库位代码")
    private String targetWareBinCode;

    @TableField(value = "pallet_no")
    @Schema(description = "托盘号")
    private String palletNo;

    @TableField(value = "target_pallet_no")
    @Schema(description = "目标托盘号")
    private String targetPalletNo;

    @TableField(value = "stock_event_id")
    @Schema(description = "库存变动记录主键")
    private String stockEventId;

    @TableField(value = "parent_pick_item_id")
    @Schema(description = "原拣货明细主键")
    private String parentPickItemId;

    @TableField(value = "exception_reason")
    @Schema(description = "现场异常原因")
    private String exceptionReason;

    @TableField(value = "exception_id")
    @Schema(description = "反馈异常人主键")
    private String exceptionId;

    @TableField(value = "exception_time")
    @Schema(description = "反馈异常时间")
    private LocalDateTime exceptionTime;

    @TableField(value = "adjust_reason")
    @Schema(description = "调整库存来源原因")
    private String adjustReason;

    @TableField(value = "cancel_id")
    @Schema(description = "撤销人主键")
    private String cancelId;

    @TableField(value = "cancel_time")
    @Schema(description = "撤销时间")
    private LocalDateTime cancelTime;

    @TableField(value = "plan_area")
    @Schema(description = "计划面积")
    private BigDecimal planArea;

    @TableField(value = "pick_area")
    @Schema(description = "实拣面积")
    private BigDecimal pickArea;

    @TableField(value = "review_area")
    @Schema(description = "累计复核面积")
    private BigDecimal reviewArea;

    @TableField(value = "area_unit")
    @Schema(description = "面积单位代码")
    private String areaUnit;

    @TableField(value = "plan_piece")
    @Schema(description = "分配件数")
    private BigDecimal planPiece;

    @TableField(value = "plan_qty")
    @Schema(description = "分配数量")
    private BigDecimal planQty;

    @TableField(value = "plan_volume")
    @Schema(description = "分配体积")
    private BigDecimal planVolume;

    @TableField(value = "plan_net_weight")
    @Schema(description = "分配净重")
    private BigDecimal planNetWeight;

    @TableField(value = "plan_gross_weight")
    @Schema(description = "分配毛重")
    private BigDecimal planGrossWeight;

    @TableField(value = "pick_piece")
    @Schema(description = "实拣件数")
    private BigDecimal pickPiece;

    @TableField(value = "pick_qty")
    @Schema(description = "实拣数量")
    private BigDecimal pickQty;

    @TableField(value = "pick_volume")
    @Schema(description = "实拣体积")
    private BigDecimal pickVolume;

    @TableField(value = "pick_net_weight")
    @Schema(description = "实拣净重")
    private BigDecimal pickNetWeight;

    @TableField(value = "pick_gross_weight")
    @Schema(description = "实拣毛重")
    private BigDecimal pickGrossWeight;

    @TableField(value = "review_piece")
    @Schema(description = "累计复核件数")
    private BigDecimal reviewPiece;

    @TableField(value = "review_qty")
    @Schema(description = "累计复核数量")
    private BigDecimal reviewQty;

    @TableField(value = "review_volume")
    @Schema(description = "累计复核体积")
    private BigDecimal reviewVolume;

    @TableField(value = "review_net_weight")
    @Schema(description = "累计复核净重")
    private BigDecimal reviewNetWeight;

    @TableField(value = "review_gross_weight")
    @Schema(description = "累计复核毛重")
    private BigDecimal reviewGrossWeight;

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

    @TableField(value = "pick_id")
    @Schema(description = "拣货人主键")
    private String pickId;

    @TableField(value = "pick_time")
    @Schema(description = "拣货时间")
    private LocalDateTime pickTime;

    @TableField(value = "item_ext_json")
    @Schema(description = "明细扩展JSON")
    private String itemExtJson;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
