package com.joeableframework.ecwms.modules.rule.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.math.BigDecimal;
import java.util.List;

@Value
@Schema(description = "单次推荐")
public class Allocation {

    @Schema(description = "库位或库存来源")
    String key;

    @Schema(description = "库位编码")
    String bin;

    @Schema(description = "主数量")
    BigDecimal qty;

    @Schema(description = "分配方式")
    String mode;

    @Schema(description = "分配时比较值")
    List<String> ranking;
}
