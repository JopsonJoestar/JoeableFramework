package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.WareBinTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "库位资料")
public class WareBinRow extends AuditResult {

    @Schema(description = "库位主键")
    private String wareBinId;

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "库位编码")
    private String wareBinCode;

    @Schema(description = "库位名称")
    private String wareBinName;

    @Schema(description = "库区主键")
    private String wareZoneId;

    @Schema(description = "库位条码")
    private String wareBinBarcode;

    @Schema(description = "库位类型")
    private WareBinTypeEnum wareBinType;

    @Schema(description = "库位长")
    private BigDecimal wareBinLength;

    @Schema(description = "库位宽")
    private BigDecimal wareBinWidth;

    @Schema(description = "库位高")
    private BigDecimal wareBinHeight;

    @Schema(description = "最大数量")
    private BigDecimal maxQty;

    @Schema(description = "最大体积")
    private BigDecimal maxVolume;

    @Schema(description = "最大面积")
    private BigDecimal maxArea;

    @Schema(description = "最大毛重")
    private BigDecimal maxWeight;

    @Schema(description = "最大托盘数量")
    private BigDecimal maxPalletQty;

    @Schema(description = "数量单位编码")
    private String qtyUnit;

    @Schema(description = "体积单位编码")
    private String volumeUnit;

    @Schema(description = "面积单位编码")
    private String areaUnit;

    @Schema(description = "重量单位编码")
    private String weightUnit;

    @Schema(description = "尺寸单位编码")
    private String sizeUnit;

    @Schema(description = "排号")
    private Integer wareBinRow;

    @Schema(description = "列号")
    private Integer wareBinColumn;

    @Schema(description = "层号")
    private Integer wareBinLayer;

    @Schema(description = "上架次序")
    private Integer putOrder;

    @Schema(description = "拣货次序")
    private Integer pickOrder;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "版本号")
    private Long version;

    @Schema(description = "所属库区名称")
    private String wareZoneName;
}
