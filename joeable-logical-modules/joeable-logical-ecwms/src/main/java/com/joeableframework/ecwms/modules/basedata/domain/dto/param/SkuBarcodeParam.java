package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.ecwms.common.enums.PackLevelEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "商品条码明细")
public class SkuBarcodeParam {

    @Schema(description = "商品条码主键")
    @Size(max = 32)
    private String skuBarcodeId;

    @Schema(description = "扫描条码")
    @NotBlank
    @Size(max = 100)
    private String barcode;

    @Schema(description = "对应包装层级")
    @NotNull
    private PackLevelEnum packLevel;

    @Schema(description = "是否启用")
    @NotNull
    private Boolean enabled;

    @Schema(description = "备注")
    @Size(max = 500)
    private String remark;

    @Schema(description = "包装主键")
    @NotBlank
    @Size(max = 32)
    private String packId;
}
