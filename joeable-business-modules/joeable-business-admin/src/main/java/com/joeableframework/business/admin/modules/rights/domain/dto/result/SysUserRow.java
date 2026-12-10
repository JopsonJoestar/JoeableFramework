package com.joeableframework.business.admin.modules.rights.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.time.LocalDateTime;

@Value
@Schema(description = "系统用户列表行")
public class SysUserRow {

    @Schema(description = "用户 ID")
    String sysUserId;

    @Schema(description = "登录账号")
    String sysUserCode;

    @Schema(description = "显示名称")
    String sysUserName;

    @Schema(description = "是否启用")
    Boolean enabled;

    @Schema(description = "手机号")
    String sysUserMobile;

    @Schema(description = "邮箱")
    String sysUserEmail;

    @Schema(description = "头像文件 ID")
    String avatarFileId;

    @Schema(description = "最近成功登录时间")
    LocalDateTime lastLoginTime;

    @Schema(description = "创建时间")
    LocalDateTime createTime;
}
