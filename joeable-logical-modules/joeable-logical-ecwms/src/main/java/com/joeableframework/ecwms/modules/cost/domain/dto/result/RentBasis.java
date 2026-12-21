package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import com.joeableframework.ecwms.common.enums.CostFormulaEnum;
import com.joeableframework.ecwms.common.enums.RentStartEnum;
import com.joeableframework.ecwms.modules.cost.engine.pricing.CostPriceEngine;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@Schema(description = "单日仓租的来源、事件和计价快照")
public class RentBasis {

    @Schema(description = "合同主键")
    private String costContractId;

    @Schema(description = "合同版本")
    private Integer contractRevision;

    @Schema(description = "合同编号")
    private String contractNo;

    @Schema(description = "费率名称")
    private String rateName;

    @Schema(description = "费率编号")
    private String rateNo;

    @Schema(description = "费率版本")
    private Long rateVersion;

    @Schema(description = "合同费率版本")
    private Long linkVersion;

    @Schema(description = "币别")
    private String currencyCode;

    @Schema(description = "计价方式")
    private CostFormulaEnum formulaCode;

    @Schema(description = "单价")
    private BigDecimal unitPrice;

    @Schema(description = "最低收费")
    private BigDecimal minimumAmount;

    @Schema(description = "是否按账期汇总计价")
    private Boolean periodPricing;

    @Schema(description = "本次计价数量")
    private BigDecimal pricingValue;

    @Schema(description = "本次计价金额，整期计价在最后一天展示")
    private BigDecimal amount;

    @Schema(description = "保底前金额")
    private BigDecimal rawAmount;

    @Schema(description = "保底补差")
    private BigDecimal minimumAdded;

    @Schema(description = "计价步骤")
    private List<CostPriceEngine.Step> steps;

    @Schema(description = "免租天数")
    private Integer freeDays;

    @Schema(description = "免租起算")
    private RentStartEnum rentStart;

    @Schema(description = "在库来源及起租日")
    private List<RentSource> sources;

    @Schema(description = "库存事件及变动后余额")
    private List<RentEvent> events;
}
