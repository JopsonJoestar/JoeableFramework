package com.joeableframework.business.admin.modules.rights.domain.dto.param;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "新增系统用户")
public class SysUserCreateParam {

    @NotBlank
    @Size(max = 50)
    @Schema(description = "登录账号", example = "alice", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sysUserCode;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "显示名称", example = "张三", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sysUserName;

    @NotBlank
    @Size(min = 15, max = 72)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "明文密码，至少 15 个字符且 UTF-8 编码最多 72 字节",
            accessMode = Schema.AccessMode.WRITE_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
    private String sysUserPwd;

    @Schema(description = "是否启用", defaultValue = "true")
    private Boolean enabled;

    @Size(max = 30)
    @Schema(description = "手机号")
    private String sysUserMobile;

    @Email
    @Size(max = 254)
    @Schema(description = "邮箱")
    private String sysUserEmail;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;

    public void setSysUserCode(String sysUserCode) {
        this.sysUserCode = sysUserCode == null ? null : sysUserCode.strip();
    }
}
