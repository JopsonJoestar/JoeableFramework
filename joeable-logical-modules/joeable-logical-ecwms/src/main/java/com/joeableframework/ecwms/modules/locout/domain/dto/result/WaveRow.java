package com.joeableframework.ecwms.modules.locout.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "拣货波次")
public class WaveRow {

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "波次主键")
    private String locoutJobWaveId;

    @Schema(description = "波次号")
    private String locoutJobWaveNo;

    @Schema(description = "委托人")
    private String entrusterName;

    @Schema(description = "承运商")
    private String carrierName;

    @Schema(description = "是否保税")
    private Boolean bonded;

    @Schema(description = "波次状态")
    private Integer waveStatus;

    @Schema(description = "开始时间")
    private LocalDateTime startTime;

    @Schema(description = "结束时间")
    private LocalDateTime finishTime;

    @Schema(description = "作废原因")
    private String cancelReason;

    @Schema(description = "作业数")
    private Long jobCount;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "版本号")
    private Long version;
}
