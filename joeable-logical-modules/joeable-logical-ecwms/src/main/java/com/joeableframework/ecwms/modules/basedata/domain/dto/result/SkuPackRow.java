package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "商品包装数据")
public class SkuPackRow {

    @Schema(description = "包装主键")
    private String packId;

    @Schema(description = "托盘描述")
    private String palletDesc;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "商品包装主键")
    private String skuPackId;

    @Schema(description = "包装档案")
    private PackRow pack;
}
