package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import com.joeableframework.ecwms.common.enums.StockChangeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "每日仓租对应的实际库存流水与计量变化")
public class RentMovement {

    @Schema(description = "库存变动明细主键")
    private String stockEventItemId;

    @Schema(description = "库存来源主键")
    private String stockOriginId;

    @Schema(description = "变动类型")
    private StockChangeEnum changeType;

    @Schema(description = "实物托盘")
    private String palletNo;

    @Schema(description = "原计量增减值")
    private BigDecimal originalValue;

    @Schema(description = "换算后增减值")
    private BigDecimal convertedValue;
}
