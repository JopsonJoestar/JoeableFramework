package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.common.enums.RentMethodEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "仓租每日依据及历史差异")
public class RentRow {

    @Schema(description = "每日依据主键")
    private String costRentDayId;

    @Schema(description = "合同费率关系主键")
    private String costContractRateId;

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "仓库时区")
    private String timeZone;

    @Schema(description = "计费日")
    private LocalDate rentDate;

    @Schema(description = "核算版本")
    private Integer revisionNo;

    @Schema(description = "仓租口径")
    private RentMethodEnum rentMethod;

    @Schema(description = "计费依据")
    private CostBasisEnum costBasis;

    @Schema(description = "计费单位")
    private String costUnit;

    @Schema(description = "期初库存")
    private BigDecimal openingValue;

    @Schema(description = "外部收货")
    private BigDecimal inboundValue;

    @Schema(description = "装车出库")
    private BigDecimal outboundValue;

    @Schema(description = "盘盈")
    private BigDecimal gainValue;

    @Schema(description = "盘亏")
    private BigDecimal lossValue;

    @Schema(description = "内部拆托合托净增减")
    private BigDecimal palletDeltaValue;

    @Schema(description = "期末库存")
    private BigDecimal closingValue;

    @Schema(description = "当日应计占用量")
    private BigDecimal occupiedValue;

    @Schema(description = "实物峰值")
    private BigDecimal peakValue;

    @Schema(description = "日末免租量")
    private BigDecimal freeValue;

    @Schema(description = "期初免租转入应计量")
    private BigDecimal maturedValue;

    @Schema(description = "转入前应计期初")
    private BigDecimal billableOpening;

    @Schema(description = "应计结存")
    private BigDecimal billableClosing;

    @Schema(description = "应计峰值")
    private BigDecimal billablePeak;

    @Schema(description = "实际计费值")
    private BigDecimal costValue;

    @Schema(description = "记账截止时间")
    private LocalDateTime cutoffTime;

    @Schema(description = "计算输入及结果摘要")
    private String calculationHash;

    @Schema(description = "费率名称")
    private String rateName;

    @Schema(description = "币别")
    private String currencyCode;

    @Schema(description = "本日列示的计价金额")
    private BigDecimal amount;

    @Schema(description = "账期汇总计价")
    private Boolean periodPricing;

    @Schema(description = "未落库的试算明细")
    private RentBasis basis;

    @Schema(description = "是否与历史版本有差异")
    private Boolean changed;

    @Schema(description = "上版计费值")
    private BigDecimal previousValue;

    @Schema(description = "上版金额")
    private BigDecimal previousAmount;
}
