package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "启停扩展字段")
public class ExtFieldConfigEnabledParam {

    @Schema(description = "扩展字段配置主键")
    @NotBlank
    @Size(max = 32)
    private String extFieldConfigId;

    @Schema(description = "乐观锁版本号")
    @NotNull
    private Long version;

    @Schema(description = "是否启用")
    @NotNull
    private Boolean enabled;
}
