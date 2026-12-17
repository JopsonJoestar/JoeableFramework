package com.joeableframework.admin.modules.system.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "修改本人资料")
public class ProfileUpdateParam {

    @NotBlank(message = "用户名称不能为空")
    @Size(max = 100, message = "用户名称最多 100 个字符")
    @Schema(description = "用户名称")
    private String sysUserName;

    @Size(max = 30)
    @Schema(description = "手机号")
    private String sysUserMobile;

    @Email(message = "邮箱格式不正确")
    @Size(max = 254)
    @Schema(description = "电子邮箱")
    private String sysUserEmail;
}
