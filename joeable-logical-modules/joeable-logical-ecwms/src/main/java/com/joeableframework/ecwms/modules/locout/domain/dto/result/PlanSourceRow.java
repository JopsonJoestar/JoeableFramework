package com.joeableframework.ecwms.modules.locout.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "可选库存来源")
public class PlanSourceRow {

    @Schema(description = "库存主键")
    private String stockItemId;

    @Schema(description = "原始库存来源")
    private String stockOriginId;

    @Schema(description = "来源库位")
    private String wareBinCode;

    @Schema(description = "批次号")
    private String batchNo;

    @Schema(description = "来源托盘")
    private String palletNo;

    @Schema(description = "原始收货时间")
    private LocalDateTime receiveTime;

    @Schema(description = "有效期")
    private LocalDate expiryDate;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "该来源可分配量")
    private BigDecimal availableQty;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "本次分配量")
    private BigDecimal qty;

    @Schema(description = "拣货方式")
    private String mode;
}
