package com.joeableframework.ecwms.modules.rule.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.List;
import java.util.Map;

@Value
@Schema(description = "模拟波次")
public class WaveGroup {

    @Schema(description = "命中规则")
    String ruleName;

    @Schema(description = "委托人")
    String entrusterId;

    @Schema(description = "承运商")
    String carrierId;

    @Schema(description = "保税属性")
    Boolean bonded;

    @Schema(description = "附加分组值")
    Map<String, String> attributes;

    @Schema(description = "订单号")
    List<String> orders;
}
