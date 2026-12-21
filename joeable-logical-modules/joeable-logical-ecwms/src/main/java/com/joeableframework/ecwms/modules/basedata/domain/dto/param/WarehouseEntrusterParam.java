package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "维护服务委托人")
public class WarehouseEntrusterParam {

    @Size(max = 32)
    @Schema(description = "服务关系主键")
    private String warehouseEntrusterId;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "委托人主键")
    private String entrusterId;

    @NotNull
    @Schema(description = "是否启用")
    private Boolean enabled;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;

    @PositiveOrZero
    @Schema(description = "版本号")
    private Long version;

    @Schema(description = "移除已有关系")
    private Boolean removed;
}
