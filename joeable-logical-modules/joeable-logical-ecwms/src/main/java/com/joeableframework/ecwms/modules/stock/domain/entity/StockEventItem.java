package com.joeableframework.ecwms.modules.stock.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.StockChangeEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.mybatisplus.entity.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_stock_event_item")
@Schema(description = "库存变动明细表")
public class StockEventItem extends BaseEntity {

    @TableId(value = "stock_event_item_id")
    @Schema(description = "库存变动明细主键")
    private String stockEventItemId;

    @TableField(value = "stock_event_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "库存变动记录主键")
    private String stockEventId;

    @TableField(value = "line_no", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "行号")
    private Integer lineNo;

    @TableField(value = "pair_no", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "同一转移的配对组号")
    private Integer pairNo;

    @TableField(value = "change_type", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "库存变动类型")
    private StockChangeEnum changeType;

    @TableField(value = "biz_item_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "来源业务明细主键")
    private String bizItemId;

    @TableField(value = "stock_origin_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "库存来源主键")
    private String stockOriginId;

    @TableField(value = "stock_item_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "库存明细主键")
    private String stockItemId;

    @TableField(value = "stock_used_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "库存占用主键")
    private String stockUsedId;

    @TableField(value = "ware_bin_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "库位主键")
    private String wareBinId;

    @TableField(value = "pallet_no", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "托盘号")
    private String palletNo;

    @TableField(value = "stock_stage", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "库存存放状态")
    private StockStageEnum stockStage;

    @TableField(value = "qc_status", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "质检状态代码")
    private QcStatusEnum qcStatus;

    @TableField(value = "before_qty", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "变动前在库数量")
    private BigDecimal beforeQty;

    @TableField(value = "delta_piece", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "变动件数")
    private BigDecimal deltaPiece;

    @TableField(value = "delta_qty", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "变动数量")
    private BigDecimal deltaQty;

    @TableField(value = "delta_volume", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "变动体积")
    private BigDecimal deltaVolume;

    @TableField(value = "delta_net_weight", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "变动净重")
    private BigDecimal deltaNetWeight;

    @TableField(value = "delta_gross_weight", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "变动毛重")
    private BigDecimal deltaGrossWeight;

    @TableField(value = "after_qty", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "变动后在库数量")
    private BigDecimal afterQty;

    @TableField(value = "before_used_qty", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "变动前占用量")
    private BigDecimal beforeUsedQty;

    @TableField(value = "delta_used_qty", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "占用增减量")
    private BigDecimal deltaUsedQty;

    @TableField(value = "after_used_qty", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "变动后占用量")
    private BigDecimal afterUsedQty;

    @TableField(value = "before_frozen_qty", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "变动前冻结量")
    private BigDecimal beforeFrozenQty;

    @TableField(value = "delta_frozen_qty", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "冻结增减量")
    private BigDecimal deltaFrozenQty;

    @TableField(value = "after_frozen_qty", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "变动后冻结量")
    private BigDecimal afterFrozenQty;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "delta_area", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "变动面积")
    private BigDecimal deltaArea;

    @TableField(value = "create_id", fill = FieldFill.INSERT, updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "创建人主键")
    private String createId;

    @TableField(value = "create_time", fill = FieldFill.INSERT, updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
