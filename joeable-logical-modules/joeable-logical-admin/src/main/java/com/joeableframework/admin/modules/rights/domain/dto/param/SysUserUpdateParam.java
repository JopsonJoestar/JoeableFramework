package com.joeableframework.admin.modules.rights.domain.dto.param;

import com.joeableframework.admin.common.validation.RequiredId;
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

    @RequiredId
    @Schema(description = "用户 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sysUserId;

    @NotBlank(message = "用户名称不能为空")
    @Size(max = 100, message = "用户名称最多 100 个字符")
    @Schema(description = "用户名称", example = "张三", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sysUserName;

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
