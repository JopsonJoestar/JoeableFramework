package com.joeableframework.admin.modules.system.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;
import org.jspecify.annotations.Nullable;

@Value
@Schema(description = "本人账号资料")
public class ProfileDetail {

    @Schema(description = "用户代码")
    String sysUserCode;

    @Schema(description = "用户名称")
    String sysUserName;

    @Nullable
    @Schema(description = "手机号")
    String sysUserMobile;

    @Nullable
    @Schema(description = "电子邮箱")
    String sysUserEmail;

    @Nullable
    @Schema(description = "头像文件 ID")
    String avatarFileId;
}
