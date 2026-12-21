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

@Getter
@Setter
@TableName(value = "w_locin_job_plan_item")
@Schema(description = "入库上架计划明细表")
public class LocinJobPlanItem extends CrudEntity {

    @TableId(value = "locin_job_plan_item_id")
    @Schema(description = "入库上架计划明细主键")
    private String locinJobPlanItemId;

    @TableField(value = "locin_job_id")
    @Schema(description = "入库作业单主键")
    private String locinJobId;

    @TableField(value = "locin_job_act_item_id")
    @Schema(description = "入库作业登记明细主键")
    private String locinJobActItemId;

    @TableField(value = "locin_status")
    @Schema(description = "入库状态")
    private LocinStatusEnum locinStatus;

    @TableField(value = "put_rule_id")
    @Schema(description = "上架规则主键")
    private String putRuleId;

    @TableField(value = "rule_snapshot")
    @Schema(description = "上架规则及命中条件快照")
    private String ruleSnapshot;

    @TableField(value = "ware_bin_id")
    @Schema(description = "推荐库位主键")
    private String wareBinId;

    @TableField(value = "plan_ware_bin_code")
    @Schema(description = "计划库位代码")
    private String planWareBinCode;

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

    @TableField(value = "put_piece")
    @Schema(description = "累计上架件数")
    private BigDecimal putPiece;

    @TableField(value = "put_qty")
    @Schema(description = "累计上架数量")
    private BigDecimal putQty;

    @TableField(value = "put_volume")
    @Schema(description = "累计上架体积")
    private BigDecimal putVolume;

    @TableField(value = "put_net_weight")
    @Schema(description = "累计上架净重")
    private BigDecimal putNetWeight;

    @TableField(value = "put_gross_weight")
    @Schema(description = "累计上架毛重")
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

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "source_stock_item_id")
    @Schema(description = "待上架库存明细主键")
    private String sourceStockItemId;

    @TableField(value = "plan_area")
    @Schema(description = "计划面积")
    private BigDecimal planArea;

    @TableField(value = "put_area")
    @Schema(description = "累计上架面积")
    private BigDecimal putArea;

    @TableField(value = "area_unit")
    @Schema(description = "面积单位代码")
    private String areaUnit;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
