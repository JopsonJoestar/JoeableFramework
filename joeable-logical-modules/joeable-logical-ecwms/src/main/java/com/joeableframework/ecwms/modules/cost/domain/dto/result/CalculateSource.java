package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.common.enums.CostRateCodeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Schema(description = "本合同核算范围内的有效作业来源")
public class CalculateSource {

    @Schema(description = "计费业务节点")
    private CostNodeEnum businessNode;

    @Schema(description = "作业单号")
    private String locJobNo;

    @Schema(description = "装车单号")
    private String locoutLoadNo;

    @Schema(description = "实际业务批次")
    private String eventId;

    @Schema(description = "业务时间")
    private LocalDateTime businessTime;

    @Schema(description = "商品编码")
    private String skuCode;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "计量主数量")
    private BigDecimal qty;

    @Schema(description = "计量主单位")
    private String qtyUnit;

    @Schema(description = "本次命中的收费项目")
    private List<CostRateCodeEnum> matched;

    @Schema(description = "整单作业未完成或在其他期间完成")
    private Boolean pending;

    @Schema(description = "本条来源核算异常")
    private String error;
}
