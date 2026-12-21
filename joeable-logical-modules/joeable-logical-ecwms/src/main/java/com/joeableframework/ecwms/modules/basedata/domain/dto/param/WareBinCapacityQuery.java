package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "库位理论容量试算")
public class WareBinCapacityQuery {

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "库位长")
    private BigDecimal wareBinLength;

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "库位宽")
    private BigDecimal wareBinWidth;

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "库位高")
    private BigDecimal wareBinHeight;

    @Size(min = 3, max = 3)
    @Schema(description = "尺寸单位编码")
    private String sizeUnit;

    @Size(min = 3, max = 3)
    @Schema(description = "面积单位编码")
    private String areaUnit;

    @Size(min = 3, max = 3)
    @Schema(description = "体积单位编码")
    private String volumeUnit;
}
