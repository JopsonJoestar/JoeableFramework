package com.joeableframework.ecwms.modules.pda.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Value;

@Value
@Schema(description = "手持出库操作记录")
public class PdaOutboundRecord {

    @Schema(description = "作业单号")
    String jobNo;

    @Schema(description = "商品编码")
    String skuCode;

    @Schema(description = "复核库位、复核方式或装车单号")
    String detail;

    @Schema(description = "实际主数量")
    BigDecimal qty;

    @Schema(description = "主数量单位")
    String qtyUnit;

    @Schema(description = "操作时间")
    LocalDateTime time;

    @Schema(description = "是否为当前登录人员执行")
    boolean mine;
}
