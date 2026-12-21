package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.ecwms.common.enums.WareBinTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "修改库位")
public class WareBinUpdateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "库位主键")
    private String wareBinId;

    @NotNull
    @PositiveOrZero
    @Schema(description = "版本号")
    private Long version;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @NotBlank
    @Size(max = 50)
    @Schema(description = "库位编码")
    private String wareBinCode;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "库位名称")
    private String wareBinName;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "库区主键")
    private String wareZoneId;

    @Size(max = 100)
    @Schema(description = "库位条码")
    private String wareBinBarcode;

    @NotNull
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

    @PositiveOrZero
    @Schema(description = "排号")
    private Integer wareBinRow;

    @PositiveOrZero
    @Schema(description = "列号")
    private Integer wareBinColumn;

    @PositiveOrZero
    @Schema(description = "层号")
    private Integer wareBinLayer;

    @PositiveOrZero
    @Schema(description = "上架次序")
    private Integer putOrder;

    @PositiveOrZero
    @Schema(description = "拣货次序")
    private Integer pickOrder;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;
}
