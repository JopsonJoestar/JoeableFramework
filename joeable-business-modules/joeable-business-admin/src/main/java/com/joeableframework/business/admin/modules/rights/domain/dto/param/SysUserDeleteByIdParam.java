package com.joeableframework.business.admin.modules.rights.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "按用户 ID 删除系统用户")
public class SysUserDeleteByIdParam {

    @NotBlank
    @Schema(description = "用户 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sysUserId;
}
