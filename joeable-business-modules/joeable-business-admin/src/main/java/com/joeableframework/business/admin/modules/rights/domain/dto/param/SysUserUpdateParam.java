package com.joeableframework.business.admin.modules.rights.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "编辑系统用户资料")
public class SysUserUpdateParam {

    @NotBlank
    @Schema(description = "用户 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sysUserId;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "显示名称", example = "张三", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sysUserName;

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
}
