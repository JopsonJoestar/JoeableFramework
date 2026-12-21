package com.joeableframework.ecwms.modules.locout.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.ReviewModeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_locout_job_review_item")
@Schema(description = "出库作业复核明细表")
public class LocoutJobReviewItem extends CrudEntity {

    @TableId(value = "locout_job_review_item_id")
    @Schema(description = "出库作业复核明细主键")
    private String locoutJobReviewItemId;

    @TableField(value = "locout_job_id")
    @Schema(description = "出库作业单主键")
    private String locoutJobId;

    @TableField(value = "locout_job_task_item_id")
    @Schema(description = "出库作业任务明细主键")
    private String locoutJobTaskItemId;

    @TableField(value = "locout_status")
    @Schema(description = "出库状态")
    private LocoutStatusEnum locoutStatus;

    @TableField(value = "locout_job_pick_item_id")
    @Schema(description = "出库作业拣货明细主键")
    private String locoutJobPickItemId;

    @TableField(value = "review_mode")
    @Schema(description = "复核方式")
    private ReviewModeEnum reviewMode;

    @TableField(value = "stock_item_id")
    @Schema(description = "复核区库存明细主键")
    private String stockItemId;

    @TableField(value = "stock_used_id")
    @Schema(description = "库存占用主键")
    private String stockUsedId;

    @TableField(value = "ware_bin_id")
    @Schema(description = "复核区库位主键")
    private String wareBinId;

    @TableField(value = "ware_bin_code")
    @Schema(description = "库位代码")
    private String wareBinCode;

    @TableField(value = "pallet_no")
    @Schema(description = "托盘号")
    private String palletNo;

    @TableField(value = "barcode")
    @Schema(description = "实扫商品条码")
    private String barcode;

    @TableField(value = "event_key")
    @Schema(description = "业务执行键")
    private String eventKey;

    @TableField(value = "request_hash")
    @Schema(description = "业务请求摘要")
    private String requestHash;

    @TableField(value = "cancel_id")
    @Schema(description = "撤销人主键")
    private String cancelId;

    @TableField(value = "cancel_time")
    @Schema(description = "撤销时间")
    private LocalDateTime cancelTime;

    @TableField(value = "review_area")
    @Schema(description = "复核面积")
    private BigDecimal reviewArea;

    @TableField(value = "load_area")
    @Schema(description = "累计装车面积")
    private BigDecimal loadArea;

    @TableField(value = "area_unit")
    @Schema(description = "面积单位代码")
    private String areaUnit;

    @TableField(value = "review_piece")
    @Schema(description = "本次复核件数")
    private BigDecimal reviewPiece;

    @TableField(value = "review_qty")
    @Schema(description = "本次复核数量")
    private BigDecimal reviewQty;

    @TableField(value = "review_volume")
    @Schema(description = "本次复核体积")
    private BigDecimal reviewVolume;

    @TableField(value = "review_net_weight")
    @Schema(description = "本次复核净重")
    private BigDecimal reviewNetWeight;

    @TableField(value = "review_gross_weight")
    @Schema(description = "本次复核毛重")
    private BigDecimal reviewGrossWeight;

    @TableField(value = "load_piece")
    @Schema(description = "累计装车件数")
    private BigDecimal loadPiece;

    @TableField(value = "load_qty")
    @Schema(description = "累计装车数量")
    private BigDecimal loadQty;

    @TableField(value = "load_volume")
    @Schema(description = "累计装车体积")
    private BigDecimal loadVolume;

    @TableField(value = "load_net_weight")
    @Schema(description = "累计装车净重")
    private BigDecimal loadNetWeight;

    @TableField(value = "load_gross_weight")
    @Schema(description = "累计装车毛重")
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

    @TableField(value = "review_id")
    @Schema(description = "复核人主键")
    private String reviewId;

    @TableField(value = "review_time")
    @Schema(description = "复核时间")
    private LocalDateTime reviewTime;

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
