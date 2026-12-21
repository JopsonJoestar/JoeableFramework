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

@Getter
@Setter
@TableName(value = "w_locout_load_item")
@Schema(description = "出库装车明细表")
public class LocoutLoadItem extends CrudEntity {

    @TableId(value = "locout_load_item_id")
    @Schema(description = "出库装车明细主键")
    private String locoutLoadItemId;

    @TableField(value = "locout_load_id")
    @Schema(description = "出库装车主键")
    private String locoutLoadId;

    @TableField(value = "locout_job_id")
    @Schema(description = "出库作业单主键")
    private String locoutJobId;

    @TableField(value = "locout_job_task_item_id")
    @Schema(description = "出库作业任务明细主键")
    private String locoutJobTaskItemId;

    @TableField(value = "locout_job_pick_item_id")
    @Schema(description = "出库作业拣货明细主键")
    private String locoutJobPickItemId;

    @TableField(value = "locout_job_review_item_id")
    @Schema(description = "出库作业复核明细主键")
    private String locoutJobReviewItemId;

    @TableField(value = "locout_status")
    @Schema(description = "明细状态，限-100、0、70")
    private LocoutStatusEnum locoutStatus;

    @TableField(value = "stock_item_id")
    @Schema(description = "复核区库存明细主键")
    private String stockItemId;

    @TableField(value = "stock_used_id")
    @Schema(description = "库存占用主键")
    private String stockUsedId;

    @TableField(value = "ware_bin_id")
    @Schema(description = "库位主键")
    private String wareBinId;

    @TableField(value = "ware_bin_code")
    @Schema(description = "库位代码")
    private String wareBinCode;

    @TableField(value = "pallet_no")
    @Schema(description = "托盘号")
    private String palletNo;

    @TableField(value = "planned_piece")
    @Schema(description = "草稿计划装车件数")
    private BigDecimal plannedPiece;

    @TableField(value = "planned_qty")
    @Schema(description = "草稿计划装车主数量")
    private BigDecimal plannedQty;

    @TableField(value = "load_area")
    @Schema(description = "实装面积")
    private BigDecimal loadArea;

    @TableField(value = "area_unit")
    @Schema(description = "面积单位代码")
    private String areaUnit;

    @TableField(value = "load_piece")
    @Schema(description = "本次实装件数")
    private BigDecimal loadPiece;

    @TableField(value = "load_qty")
    @Schema(description = "本次实装数量")
    private BigDecimal loadQty;

    @TableField(value = "load_volume")
    @Schema(description = "本次实装体积")
    private BigDecimal loadVolume;

    @TableField(value = "load_net_weight")
    @Schema(description = "本次实装净重")
    private BigDecimal loadNetWeight;

    @TableField(value = "load_gross_weight")
    @Schema(description = "本次实装毛重")
    private BigDecimal loadGrossWeight;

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
