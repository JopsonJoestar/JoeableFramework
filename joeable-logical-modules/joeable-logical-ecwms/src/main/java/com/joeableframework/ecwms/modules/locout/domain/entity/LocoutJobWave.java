package com.joeableframework.ecwms.modules.locout.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.WaveStatusEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_locout_job_wave")
@Schema(description = "出库作业波次表")
public class LocoutJobWave extends CrudEntity {

    @TableId(value = "locout_job_wave_id")
    @Schema(description = "出库作业波次主键")
    private String locoutJobWaveId;

    @TableField(value = "locout_job_wave_no", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "出库作业波次号")
    private String locoutJobWaveNo;

    @TableField(value = "wave_rule_id")
    @Schema(description = "波次规则主键")
    private String waveRuleId;

    @TableField(value = "warehouse_id")
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "entruster_id")
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "carrier_id")
    @Schema(description = "承运商主键")
    private String carrierId;

    @TableField(value = "bonded")
    @Schema(description = "是否保税")
    private Boolean bonded;

    @TableField(value = "wave_status")
    @Schema(description = "拣货波次状态")
    private WaveStatusEnum waveStatus;

    @TableField(value = "start_id")
    @Schema(description = "开始拣货人主键")
    private String startId;

    @TableField(value = "start_time")
    @Schema(description = "开始拣货时间")
    private LocalDateTime startTime;

    @TableField(value = "finish_id")
    @Schema(description = "完成拣货人主键")
    private String finishId;

    @TableField(value = "finish_time")
    @Schema(description = "完成拣货时间")
    private LocalDateTime finishTime;

    @TableField(value = "cancel_id")
    @Schema(description = "取消人主键")
    private String cancelId;

    @TableField(value = "cancel_time")
    @Schema(description = "取消时间")
    private LocalDateTime cancelTime;

    @TableField(value = "cancel_reason")
    @Schema(description = "取消原因")
    private String cancelReason;

    @TableField(value = "order_create_start_time")
    @Schema(description = "订单创建时间起")
    private LocalDateTime orderCreateStartTime;

    @TableField(value = "order_create_end_time")
    @Schema(description = "订单创建时间止")
    private LocalDateTime orderCreateEndTime;

    @TableField(value = "max_order_count")
    @Schema(description = "最大订单数量")
    private Integer maxOrderCount;

    @TableField(value = "rule_snapshot")
    @Schema(description = "组波规则和参数快照")
    private String ruleSnapshot;

    @TableField(value = "audit_id")
    @Schema(description = "审核人主键")
    private String auditId;

    @TableField(value = "audit_time")
    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @TableField(value = "pick_list_print_count")
    @Schema(description = "拣货单打印次数")
    private Integer pickListPrintCount;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
