package com.joeableframework.ecwms.modules.rule.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.math.BigDecimal;
import java.util.List;

@Value
@Schema(description = "库位、库存或订单的评估结果")
public class Candidate {

    @Schema(description = "唯一行标识")
    String key;

    @Schema(description = "库位编码")
    String bin;

    @Schema(description = "可用量或容量")
    BigDecimal available;

    @Schema(description = "排除原因或候选状态")
    String reason;

    @Schema(description = "按比较顺序列出的优先依据")
    List<String> ranking;
}
