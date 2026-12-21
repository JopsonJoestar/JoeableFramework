package com.joeableframework.ecwms.modules.locout.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "可入波作业")
public class WaveJobRow {

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "作业单主键")
    private String locoutJobId;

    @Schema(description = "作业号")
    private String locoutJobNo;

    @Schema(description = "订单号")
    private String locoutOrderNo;

    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "委托人")
    private String entrusterName;

    @Schema(description = "波次主键")
    private String locoutJobWaveId;

    @Schema(description = "承运商主键")
    private String carrierId;

    @Schema(description = "承运商")
    private String carrierName;

    @Schema(description = "是否保税")
    private Boolean bonded;

    @Schema(description = "平台")
    private String platformCode;

    @Schema(description = "预计发货")
    private LocalDateTime sendingTime;

    @Schema(description = "版本号")
    private Long version;
}
