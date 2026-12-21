package com.joeableframework.ecwms.modules.rule.domain.dto.param;

import com.joeableframework.ecwms.common.enums.LocoutTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "模拟待组波订单")
public class OrderSample {

    @Schema(description = "订单号")
    @NotBlank
    @Size(max = 80)
    private String orderNo;

    @Schema(description = "委托人")
    @NotBlank
    @Size(max = 32)
    private String entrusterId;

    @Schema(description = "承运商")
    @NotBlank
    @Size(max = 32)
    private String carrierId;

    @Schema(description = "保税")
    @NotNull
    private Boolean bonded;

    @Schema(description = "已审核")
    @NotNull
    private Boolean audited;

    @Schema(description = "已入波")
    @NotNull
    private Boolean grouped;

    @Schema(description = "平台")
    @Size(max = 80)
    private String platform;

    @Schema(description = "出库类型")
    @NotNull
    private LocoutTypeEnum locoutType;

    @Schema(description = "快递公司")
    @Size(max = 80)
    private String express;

    @Schema(description = "收货方标识")
    @Size(max = 80)
    private String consignee;

    @Schema(description = "车牌")
    @Size(max = 50)
    private String vehicle;

    @Schema(description = "创建时间")
    @NotNull
    private LocalDateTime created;

    @Schema(description = "预计发货时间")
    private LocalDateTime sending;

    @Schema(description = "要求交货时间")
    private LocalDateTime delivery;
}
