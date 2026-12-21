package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "出库订单作废或删除")
public class LocoutOrderActionParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "出库订单主键")
    private String locoutOrderId;

    @NotNull
    @Schema(description = "乐观锁版本号")
    private Long version;
}
