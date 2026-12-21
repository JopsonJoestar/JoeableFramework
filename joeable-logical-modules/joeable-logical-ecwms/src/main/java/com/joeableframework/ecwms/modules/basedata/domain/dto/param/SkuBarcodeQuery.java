package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "按委托人及条码查找商品")
public class SkuBarcodeQuery {

    @Schema(description = "委托人主键")
    @NotBlank
    @Size(max = 32)
    private String entrusterId;

    @Schema(description = "扫描条码")
    @NotBlank
    @Size(max = 100)
    private String barcode;

    @Schema(description = "凭仓库服务关系查询时传入的仓库主键")
    @Size(max = 32)
    private String warehouseId;
}
