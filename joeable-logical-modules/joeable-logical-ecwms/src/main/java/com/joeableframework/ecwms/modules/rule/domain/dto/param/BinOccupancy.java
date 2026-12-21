package com.joeableframework.ecwms.modules.rule.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Schema(description = "存放或待上架占用，计量按目标库位单位")
public class BinOccupancy {

    @Schema(description = "库位")
    @NotBlank
    @Size(max = 32)
    private String wareBinId;

    @Schema(description = "是否待上架")
    @NotNull
    private Boolean planned;

    @Schema(description = "委托人")
    @Size(max = 32)
    private String entrusterId;

    @Schema(description = "货主标识")
    @Size(max = 80)
    private String shipperId;

    @Schema(description = "商品")
    @Size(max = 32)
    private String skuId;

    @Schema(description = "包装")
    @Size(max = 32)
    private String packId;

    @Schema(description = "供应商标识")
    @Size(max = 80)
    private String supplierId;

    @Schema(description = "批号")
    @Size(max = 100)
    private String batchNo;

    @Schema(description = "生产日期")
    private LocalDate productionDate;

    @Schema(description = "托盘号")
    @Size(max = 100)
    private String palletNo;

    @Schema(description = "数量")
    @NotNull
    @Positive
    @Digits(integer = 12, fraction = 6)
    private BigDecimal qty;

    @Schema(description = "体积")
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    private BigDecimal volume;

    @Schema(description = "面积")
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    private BigDecimal area;

    @Schema(description = "毛重")
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    private BigDecimal gross;
}
