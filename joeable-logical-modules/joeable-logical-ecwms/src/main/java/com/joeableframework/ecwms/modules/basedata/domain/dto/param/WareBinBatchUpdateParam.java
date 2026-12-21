package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.ecwms.common.enums.WareBinTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@Schema(description = "批量修改库位，仅非空字段参与写入")
public class WareBinBatchUpdateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @NotEmpty
    @Size(max = 1000)
    @Schema(description = "选中的库位及其原版本")
    private List<@NotNull @Valid WareBinSelectionParam> items;

    @Schema(description = "库位类型")
    private WareBinTypeEnum wareBinType;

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

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "最大数量")
    private BigDecimal maxQty;

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "最大体积")
    private BigDecimal maxVolume;

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "最大面积")
    private BigDecimal maxArea;

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "最大毛重")
    private BigDecimal maxWeight;

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "最大托盘数量")
    private BigDecimal maxPalletQty;

    @Size(min = 3, max = 3)
    @Schema(description = "数量单位编码")
    private String qtyUnit;

    @Size(min = 3, max = 3)
    @Schema(description = "体积单位编码")
    private String volumeUnit;

    @Size(min = 3, max = 3)
    @Schema(description = "面积单位编码")
    private String areaUnit;

    @Size(min = 3, max = 3)
    @Schema(description = "重量单位编码")
    private String weightUnit;

    @Size(min = 3, max = 3)
    @Schema(description = "尺寸单位编码")
    private String sizeUnit;

    @Schema(description = "是否启用")
    private Boolean enabled;
}
