package com.joeableframework.ecwms.modules.stock.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "未释放的库存占用或冻结")
public class StockRestriction {

    @Schema(description = "业务单号")
    private String bizNo;

    @Schema(description = "移仓、出库或冻结")
    private String kind;

    @Schema(description = "冻结原因代码")
    private String reason;

    @Schema(description = "剩余受限数量")
    private BigDecimal qty;

    @Schema(description = "生效时间")
    private LocalDateTime time;
}
