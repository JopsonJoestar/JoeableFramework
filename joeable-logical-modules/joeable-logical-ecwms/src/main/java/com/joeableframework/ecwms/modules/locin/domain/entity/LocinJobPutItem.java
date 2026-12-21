package com.joeableframework.ecwms.modules.locin.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_locin_job_put_item")
@Schema(description = "入库上架明细表")
public class LocinJobPutItem extends CrudEntity {

    @TableId(value = "locin_job_put_item_id")
    @Schema(description = "入库上架明细主键")
    private String locinJobPutItemId;

    @TableField(value = "locin_job_id")
    @Schema(description = "入库作业单主键")
    private String locinJobId;

    @TableField(value = "locin_job_act_item_id")
    @Schema(description = "入库作业登记明细主键")
    private String locinJobActItemId;

    @TableField(value = "locin_job_plan_item_id")
    @Schema(description = "入库上架计划明细主键")
    private String locinJobPlanItemId;

    @TableField(value = "locin_status")
    @Schema(description = "入库状态")
    private LocinStatusEnum locinStatus;

    @TableField(value = "stock_origin_id")
    @Schema(description = "库存来源主键")
    private String stockOriginId;

    @TableField(value = "source_stock_item_id")
    @Schema(description = "来源库存明细主键")
    private String sourceStockItemId;

    @TableField(value = "target_stock_item_id")
    @Schema(description = "目标库存明细主键")
    private String targetStockItemId;

    @TableField(value = "ware_bin_id")
    @Schema(description = "实际目标库位主键")
    private String wareBinId;

    @TableField(value = "ware_bin_code")
    @Schema(description = "上架时库位编码")
    private String wareBinCode;

    @TableField(value = "pallet_no")
    @Schema(description = "托盘号")
    private String palletNo;

    @TableField(value = "put_piece")
    @Schema(description = "上架件数")
    private BigDecimal putPiece;

    @TableField(value = "put_qty")
    @Schema(description = "上架数量")
    private BigDecimal putQty;

    @TableField(value = "put_volume")
    @Schema(description = "上架体积")
    private BigDecimal putVolume;

    @TableField(value = "put_net_weight")
    @Schema(description = "上架净重")
    private BigDecimal putNetWeight;

    @TableField(value = "put_gross_weight")
    @Schema(description = "上架毛重")
    private BigDecimal putGrossWeight;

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

    @TableField(value = "put_id")
    @Schema(description = "上架人主键")
    private String putId;

    @TableField(value = "put_time")
    @Schema(description = "上架时间")
    private LocalDateTime putTime;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "put_area")
    @Schema(description = "实际上架面积")
    private BigDecimal putArea;

    @TableField(value = "area_unit")
    @Schema(description = "面积单位代码")
    private String areaUnit;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
