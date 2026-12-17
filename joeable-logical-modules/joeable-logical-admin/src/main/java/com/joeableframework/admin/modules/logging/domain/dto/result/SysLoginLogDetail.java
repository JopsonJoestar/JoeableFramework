package com.joeableframework.admin.modules.logging.domain.dto.result;

import com.joeableframework.admin.common.enums.LoginEventTypeEnum;
import com.joeableframework.admin.common.enums.LoginReasonEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "登录日志详情")
public class SysLoginLogDetail {

    @Schema(description = "登录日志主键")
    private String sysLoginLogId;

    @Schema(description = "用户 ID")
    private String sysUserId;

    @Schema(description = "用户代码")
    private String sysUserCode;

    @Schema(description = "用户名称")
    private String sysUserName;

    @Schema(description = "权限身份 ID")
    private String sysRightsId;

    @Schema(description = "组织 ID")
    private String sysOrgId;

    @Schema(description = "组织编码")
    private String sysOrgCode;

    @Schema(description = "组织名称")
    private String sysOrgName;

    @Schema(description = "角色 ID")
    private String sysRoleId;

    @Schema(description = "角色编码")
    private String sysRoleCode;

    @Schema(description = "角色名称")
    private String sysRoleName;

    @Schema(description = "登录事件类型")
    private LoginEventTypeEnum loginEventType;

    @Schema(description = "来源 IP")
    private String loginIp;

    @Schema(description = "浏览器及版本")
    private String browser;

    @Schema(description = "操作系统")
    private String operatingSystem;

    @Schema(description = "业务返回码")
    private Integer resultCode;

    @Schema(description = "结果原因")
    private LoginReasonEnum reason;

    @Schema(description = "事件时间，UTC")
    private LocalDateTime loginTime;

    @Schema(description = "链路 ID")
    private String traceId;
}
