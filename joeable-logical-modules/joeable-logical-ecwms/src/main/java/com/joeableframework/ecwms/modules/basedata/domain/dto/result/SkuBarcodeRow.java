package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.joeableframework.ecwms.common.enums.PackLevelEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "商品条码数据")
public class SkuBarcodeRow {

    @Schema(description = "商品条码主键")
    private String skuBarcodeId;

    @Schema(description = "扫描条码")
    private String barcode;

    @Schema(description = "对应包装层级")
    private PackLevelEnum packLevel;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "包装主键")
    private String packId;
}
