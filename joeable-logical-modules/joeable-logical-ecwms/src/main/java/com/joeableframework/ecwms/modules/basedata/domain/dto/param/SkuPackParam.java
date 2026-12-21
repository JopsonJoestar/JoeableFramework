package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "商品包装明细")
public class SkuPackParam {

    @Schema(description = "包装主键")
    @NotBlank
    @Size(max = 32)
    private String packId;

    @Schema(description = "托盘描述")
    @Size(max = 255)
    private String palletDesc;

    @Schema(description = "是否启用")
    @NotNull
    private Boolean enabled;

    @Schema(description = "备注")
    @Size(max = 500)
    private String remark;

    @Schema(description = "商品包装主键")
    @Size(max = 32)
    private String skuPackId;
}
