package com.joeableframework.ecwms.modules.cost.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.ChargeScopeEnum;
import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostGenerationEnum;
import com.joeableframework.ecwms.common.enums.CostJobTypeEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.common.enums.CostRateCodeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "f_cost_item")
@Schema(description = "费用明细表")
public class CostItem extends CrudEntity {

    @TableId(value = "cost_item_id")
    @Schema(description = "费用明细主键")
    private String costItemId;

    @TableField(value = "cost_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "费用主键")
    private String costId;

    @TableField(value = "cost_contract_rate_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "合同费率关系主键")
    private String costContractRateId;

    @TableField(value = "billing_key", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "同一收费事实的稳定业务键")
    private String billingKey;

    @TableField(value = "revision_no", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费版本，从1开始")
    private Integer revisionNo;

    @TableField(value = "original_item_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "被调整的原费用明细主键")
    private String originalItemId;

    @TableField(value = "adjust_reason", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "明细调整原因")
    private String adjustReason;

    @TableField(value = "adjust_amount", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "明细差额")
    private BigDecimal adjustAmount;

    @TableField(value = "charge_scope", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费范围")
    private ChargeScopeEnum chargeScope;

    @TableField(value = "billing_object", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费对象标识")
    private String billingObject;

    @TableField(value = "source_json", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "业务依据集合与计量快照")
    private String sourceJson;

    @TableField(value = "manual_reason", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "手工费用依据")
    private String manualReason;

    @TableField(value = "provider_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "实际服务商主键")
    private String providerId;

    @TableField(value = "locout_load_no", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "关联装车单号快照")
    private String locoutLoadNo;

    @TableField(value = "previous_item_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "上一版费用明细主键")
    private String previousItemId;

    @TableField(value = "loc_job_type", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "作业类型代码")
    private CostJobTypeEnum locJobType;

    @TableField(value = "loc_job_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "关联作业主键")
    private String locJobId;

    @TableField(value = "loc_job_no", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "关联作业单号快照")
    private String locJobNo;

    @TableField(value = "loc_job_item_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "来源作业明细主键")
    private String locJobItemId;

    @TableField(value = "locout_load_item_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "装车明细主键")
    private String locoutLoadItemId;

    @TableField(value = "cost_rent_day_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "每日仓租依据主键")
    private String costRentDayId;

    @TableField(value = "business_node", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "业务节点")
    private CostNodeEnum businessNode;

    @TableField(value = "generation_type", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "费用生成类型代码")
    private CostGenerationEnum generationType;

    @TableField(value = "cost_rate_code", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "费率代码")
    private CostRateCodeEnum costRateCode;

    @TableField(value = "ie_tag", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "费用收支方向")
    private CostDirectionEnum ieTag;

    @TableField(value = "currency_code", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "币别代码")
    private String currencyCode;

    @TableField(value = "decimal_places", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费金额小数位快照")
    private Integer decimalPlaces;

    @TableField(value = "bonded", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "是否保税")
    private Boolean bonded;

    @TableField(value = "sku_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "商品主键")
    private String skuId;

    @TableField(value = "sku_code", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "商品代码")
    private String skuCode;

    @TableField(value = "batch_no", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "批次号")
    private String batchNo;

    @TableField(value = "pallet_no", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "托盘号")
    private String palletNo;

    @TableField(value = "pack_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "包装主键")
    private String packId;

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

    @TableField(value = "cost_piece", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费件数")
    private BigDecimal costPiece;

    @TableField(value = "cost_qty", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费数量")
    private BigDecimal costQty;

    @TableField(value = "cost_volume", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费体积")
    private BigDecimal costVolume;

    @TableField(value = "cost_net_weight", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费净重")
    private BigDecimal costNetWeight;

    @TableField(value = "cost_gross_weight", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费毛重")
    private BigDecimal costGrossWeight;

    @TableField(value = "cost_basis", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费依据")
    private CostBasisEnum costBasis;

    @TableField(value = "cost_unit", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费单位代码")
    private String costUnit;

    @TableField(value = "cost_value", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "计费值")
    private BigDecimal costValue;

    @TableField(value = "price", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "单价")
    private BigDecimal price;

    @TableField(value = "amount", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "费用金额")
    private BigDecimal amount;

    @TableField(value = "cost_start_time", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "区间计费开始时间")
    private LocalDateTime costStartTime;

    @TableField(value = "cost_end_time", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "区间计费结束时间")
    private LocalDateTime costEndTime;

    @TableField(value = "cost_time", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "费用时间")
    private LocalDateTime costTime;

    @TableField(value = "cancel_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "取消人主键")
    private String cancelId;

    @TableField(value = "cancel_time", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "取消时间")
    private LocalDateTime cancelTime;

    @TableField(value = "cancel_reason", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "取消原因")
    private String cancelReason;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "remark", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "备注")
    private String remark;
}
