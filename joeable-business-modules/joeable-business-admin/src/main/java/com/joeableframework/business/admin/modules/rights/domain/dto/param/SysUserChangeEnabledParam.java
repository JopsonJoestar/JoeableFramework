package com.joeableframework.business.admin.modules.rights.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "启停系统用户")
public class SysUserChangeEnabledParam {

    @NotBlank
    @Schema(description = "用户 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sysUserId;

    @NotNull
    @Schema(description = "目标启用状态", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean enabled;
}
