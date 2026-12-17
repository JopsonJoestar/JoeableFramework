package com.joeableframework.admin.modules.rights.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "系统用户详情")
public class SysUserDetail extends AuditResult {

    @Schema(description = "用户 ID")
    private String sysUserId;

    @Schema(description = "用户代码")
    private String sysUserCode;

    @Schema(description = "用户名称")
    private String sysUserName;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "手机号")
    private String sysUserMobile;

    @Schema(description = "邮箱")
    private String sysUserEmail;

    @Schema(description = "头像文件 ID")
    private String avatarFileId;

    @Schema(description = "最近成功登录时间")
    private LocalDateTime lastLoginTime;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "最近成功登录 IP")
    private String lastLoginIp;

    @Schema(description = "登录锁定截止时间")
    private LocalDateTime loginLockedUntil;
}
