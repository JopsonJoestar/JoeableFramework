package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@Schema(description = "单份合同试算及异常")
public class CalculatePreview {

    @Schema(description = "合同版本主键")
    private String costContractId;

    @Schema(description = "合同编号")
    private String contractNo;

    @Schema(description = "合同名称")
    private String contractName;

    @Schema(description = "合同版本")
    private Integer revisionNo;

    @Schema(description = "计费开始（含）")
    private LocalDate start;

    @Schema(description = "计费结束（不含）")
    private LocalDate end;

    @Schema(description = "允许正式核算")
    private Boolean closed;

    @Schema(description = "试算摘要")
    private String fingerprint;

    @Schema(description = "币别")
    private String currencyCode;

    @Schema(description = "收支方向")
    private CostDirectionEnum ieTag;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "自动费用合计")
    private BigDecimal total;

    @Schema(description = "当前费用单号")
    private String costNo;

    @Schema(description = "现有费用状态")
    private CostStatusEnum costStatus;

    @Schema(description = "参与核算的仓租天数")
    private Long rentDays;

    @Schema(description = "异常列表")
    private List<String> errors;

    @Schema(description = "试算行")
    private List<CalculateLine> lines;

    @Schema(description = "本期作业依据及匹配结果")
    private List<CalculateSource> sources;
}
