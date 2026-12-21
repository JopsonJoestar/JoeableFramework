package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Schema(description = "完成库存事件后同时点的实物及应计结存")
public class RentEvent {

    @Schema(description = "库存事件主键")
    private String stockEventId;

    @Schema(description = "业务单据号")
    private String bizNo;

    @Schema(description = "系统过账时间")
    private LocalDateTime eventTime;

    @Schema(description = "仓库当地业务时间")
    private LocalDateTime businessTime;

    @Schema(description = "实际库存")
    private BigDecimal physical;

    @Schema(description = "应计库存")
    private BigDecimal billable;

    @Schema(description = "来源变化")
    private List<RentMovement> movements;
}
