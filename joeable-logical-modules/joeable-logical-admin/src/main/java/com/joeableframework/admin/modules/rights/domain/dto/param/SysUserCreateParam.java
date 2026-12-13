package com.joeableframework.admin.modules.rights.domain.dto.param;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.joeableframework.admin.common.validation.Password;
import com.joeableframework.admin.modules.rights.convert.SysUserCodeConverter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonDeserialize;

@Getter
@Setter
@Schema(description = "新增系统用户")
public class SysUserCreateParam {

    @JsonDeserialize(converter = SysUserCodeConverter.class)
    @NotBlank(message = "登录账号不能为空")
    @Size(max = 50, message = "登录账号最多 50 个字符")
    @Schema(description = "登录账号", example = "alice", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sysUserCode;

    @NotBlank(message = "显示名称不能为空")
    @Size(max = 100, message = "显示名称最多 100 个字符")
    @Schema(description = "显示名称", example = "张三", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sysUserName;

    @Password
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "明文密码，至少 8 个字符且 UTF-8 编码最多 72 字节",
            accessMode = Schema.AccessMode.WRITE_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
    private String sysUserPwd;

    @Schema(description = "是否启用", defaultValue = "true")
    private Boolean enabled;

    @Size(max = 30)
    @Schema(description = "手机号")
    private String sysUserMobile;

    @Email(message = "邮箱格式不正确")
    @Size(max = 254)
    @Schema(description = "邮箱")
    private String sysUserEmail;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;
}
