package com.joeableframework.ecwms.modules.pda.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "货位及已使用容量")
public class PdaPosition {

    @Schema(description = "库位主键")
    private String wareBinId;

    @Schema(description = "库位编码")
    private String wareBinCode;

    @Schema(description = "库位名称")
    private String wareBinName;

    @Schema(description = "库区名称")
    private String wareZoneName;

    @Schema(description = "库区属性")
    private String wareZoneMode;

    @Schema(description = "库区类型")
    private String wareZoneType;

    @Schema(description = "库位条码")
    private String barcode;

    @Schema(description = "启用状态")
    private Boolean enabled;

    @Schema(description = "各项容量")
    private List<PdaLimit> limits;
}
