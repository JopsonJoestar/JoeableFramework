package com.joeableframework.ecwms.modules.locner.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

@Getter
@Setter
@Schema(description = "盘点来源快照")
public class CountSource {

    @Schema(description = "盘点明细主键")
    private String locnerCountItemId;

    @Schema(description = "库存主键")
    private String stockItemId;

    @Schema(description = "库存来源主键")
    private String stockOriginId;

    @Schema(description = "来源时间")
    private LocalDateTime receiveTime;

    @Schema(description = "账面数量")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal stockQty;

    @Schema(description = "已确认盘亏数量")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal lossQty;

    @Schema(description = "最大可扣减数量")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal maxLossQty;
}
