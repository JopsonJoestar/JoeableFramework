package com.joeableframework.ecwms.modules.cost.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.common.enums.RentMethodEnum;
import com.joeableframework.mybatisplus.entity.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "f_cost_rent_day")
@Schema(description = "每日仓租计费依据表")
public class CostRentDay extends BaseEntity {

    @TableId(value = "cost_rent_day_id")
    @Schema(description = "每日仓租计费依据主键")
    private String costRentDayId;

    @TableField(value = "cost_contract_rate_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "合同费率关系主键")
    private String costContractRateId;

    @TableField(value = "rent_date", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "仓库本地计费日")
    private LocalDate rentDate;

    @TableField(value = "revision_no", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "重算版本，从1开始")
    private Integer revisionNo;

    @TableField(value = "warehouse_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "time_zone", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "仓库业务时区")
    private String timeZone;

    @TableField(value = "rent_method", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "仓租日计量方式")
    private RentMethodEnum rentMethod;

    @TableField(value = "cost_basis", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "计费依据")
    private CostBasisEnum costBasis;

    @TableField(value = "cost_unit", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "计费单位代码")
    private String costUnit;

    @TableField(value = "opening_value", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "期初计量值")
    private BigDecimal openingValue;

    @TableField(value = "inbound_value", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "当日外部收货量")
    private BigDecimal inboundValue;

    @TableField(value = "outbound_value", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "当日装车流出量")
    private BigDecimal outboundValue;

    @TableField(value = "gain_value", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "盘盈增加量")
    private BigDecimal gainValue;

    @TableField(value = "loss_value", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "盘亏减少量")
    private BigDecimal lossValue;

    @TableField(value = "pallet_delta_value", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "内部换托、合托、拆托净变动")
    private BigDecimal palletDeltaValue;

    @TableField(value = "free_value", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "期末免租量")
    private BigDecimal freeValue;

    @TableField(value = "matured_value", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "当日免租到期转入量")
    private BigDecimal maturedValue;

    @TableField(value = "billable_opening", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "应计期初")
    private BigDecimal billableOpening;

    @TableField(value = "billable_closing", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "应计结存")
    private BigDecimal billableClosing;

    @TableField(value = "billable_peak", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "同时点应计峰值")
    private BigDecimal billablePeak;

    @TableField(value = "calculation_hash", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "核算输入和结果摘要")
    private String calculationHash;

    @TableField(value = "closing_value", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "日末结存")
    private BigDecimal closingValue;

    @TableField(value = "occupied_value", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "当日占用量")
    private BigDecimal occupiedValue;

    @TableField(value = "peak_value", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "同一范围日内峰值")
    private BigDecimal peakValue;

    @TableField(value = "peak_event_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "首次达到峰值的事件，期初最高时留空")
    private String peakEventId;

    @TableField(value = "cost_value", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "选定口径的计费值")
    private BigDecimal costValue;

    @TableField(value = "cutoff_time", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "纳入事件的记账截止时间")
    private LocalDateTime cutoffTime;

    @TableField(value = "basis_snapshot", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "范围、换算、事件边界及计量依据快照")
    private String basisSnapshot;

    @TableField(value = "create_id", fill = FieldFill.INSERT, updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "创建人主键")
    private String createId;

    @TableField(value = "create_time", fill = FieldFill.INSERT, updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
