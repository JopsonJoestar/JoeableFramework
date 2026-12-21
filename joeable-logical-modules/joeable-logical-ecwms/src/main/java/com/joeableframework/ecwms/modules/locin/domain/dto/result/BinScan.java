package com.joeableframework.ecwms.modules.locin.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "扫描命中的实际库位")
public class BinScan {

    @Schema(description = "库位主键")
    private String wareBinId;

    @Schema(description = "库位编码")
    private String wareBinCode;

    @Schema(description = "库位名称")
    private String wareBinName;
}
