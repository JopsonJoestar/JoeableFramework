package com.joeableframework.ecwms.modules.locout.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@Schema(description = "单条任务计划结果")
public class TaskPlanResult {

    @Schema(description = "任务明细主键")
    private String locoutJobTaskItemId;

    @Schema(description = "作业单号")
    private String locoutJobNo;

    @Schema(description = "商品编码")
    private String skuCode;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "任务数量")
    private BigDecimal taskQty;

    @Schema(description = "主单位")
    private String qtyUnit;

    @Schema(description = "预览任务版本")
    private Long version;

    @Schema(description = "是否成功")
    private Boolean success;

    @Schema(description = "是否需要手工分配")
    private Boolean manual;

    @Schema(description = "结果提示")
    private String message;

    @Schema(description = "拣货规则")
    private String ruleName;

    @Schema(description = "预览校验值")
    private String fingerprint;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "缺少数量")
    private BigDecimal remaining;

    @Schema(description = "实际分配来源或手工候选")
    private List<PlanSourceRow> sources;
}
