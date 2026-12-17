package com.joeableframework.admin.modules.system.domain.dto.param;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.joeableframework.admin.common.validation.Password;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "修改本人密码")
public class ProfileChangePwdParam {

    @NotBlank(message = "原密码不能为空")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "原密码，UTF-8 编码最多 72 字节")
    private String oldPassword;

    @Password
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "新密码，至少 8 个字符，UTF-8 编码最多 72 字节")
    private String newPassword;
}
