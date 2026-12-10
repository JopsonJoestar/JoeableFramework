package com.joeableframework.business.admin.modules.rights.domain.dto.param;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "重置系统用户密码")
public class SysUserResetPwdParam {

    @NotBlank
    @Schema(description = "用户 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sysUserId;

    @NotBlank
    @Size(min = 15, max = 72)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "明文密码，至少 15 个字符且 UTF-8 编码最多 72 字节",
            accessMode = Schema.AccessMode.WRITE_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
    private String sysUserPwd;
}
