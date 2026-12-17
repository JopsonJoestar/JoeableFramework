package com.joeableframework.admin.modules.logging.domain.dto.result;

import com.joeableframework.admin.common.enums.LoginEventTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "登录日志列表行")
public class SysLoginLogRow {

    @Schema(description = "登录日志主键")
    private String sysLoginLogId;

    @Schema(description = "用户代码")
    private String sysUserCode;

    @Schema(description = "用户名称")
    private String sysUserName;

    @Schema(description = "组织名称")
    private String sysOrgName;

    @Schema(description = "角色名称")
    private String sysRoleName;

    @Schema(description = "登录事件类型")
    private LoginEventTypeEnum loginEventType;

    @Schema(description = "来源 IP")
    private String loginIp;

    @Schema(description = "事件时间，UTC")
    private LocalDateTime loginTime;
}
