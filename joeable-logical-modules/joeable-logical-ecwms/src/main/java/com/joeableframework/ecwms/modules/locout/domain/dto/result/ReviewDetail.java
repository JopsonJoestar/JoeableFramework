package com.joeableframework.ecwms.modules.locout.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "扫码复核工作台")
public class ReviewDetail {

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

    @Schema(description = "快递公司")
    private String expressCode;

    @Schema(description = "快递号")
    private String expressNo;

    @Schema(description = "已拣货明细")
    private List<PickRow> items;

    @Schema(description = "可扫描包装及主单位倍率")
    private List<ReviewCode> codes;

    @Schema(description = "出库状态")
    private Integer locoutStatus;

    @Schema(description = "版本号")
    private Long version;
}
