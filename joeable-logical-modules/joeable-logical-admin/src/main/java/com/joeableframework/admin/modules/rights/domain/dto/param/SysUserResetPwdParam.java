package com.joeableframework.admin.modules.rights.domain.dto.param;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.joeableframework.admin.common.validation.Password;
import com.joeableframework.admin.common.validation.RequiredId;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "重置系统用户密码")
public class SysUserResetPwdParam {

    @RequiredId
    @Schema(description = "用户 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sysUserId;

    @Password
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "明文密码，至少 8 个字符且 UTF-8 编码最多 72 字节",
            accessMode = Schema.AccessMode.WRITE_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
    private String sysUserPwd;
}
