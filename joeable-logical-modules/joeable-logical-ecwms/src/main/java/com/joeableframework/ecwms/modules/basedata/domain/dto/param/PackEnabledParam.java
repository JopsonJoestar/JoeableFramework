package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "启停包装")
public class PackEnabledParam {

    @Schema(description = "包装主键")
    @NotBlank
    @Size(max = 32)
    private String packId;

    @Schema(description = "乐观锁版本号")
    @NotNull
    private Long version;

    @Schema(description = "是否启用")
    @NotNull
    private Boolean enabled;
}
