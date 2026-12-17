package com.joeableframework.admin.modules.system.domain.audit;

import com.joeableframework.admin.common.enums.LoginEventTypeEnum;
import com.joeableframework.admin.common.enums.LoginReasonEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "当前请求中逐步采集的登录或登出审计信息")
public class LoginAuditContext {

    @Nullable
    @Schema(description = "用户 ID")
    private String sysUserId;

    @Nullable
    @Schema(description = "用户代码")
    private String sysUserCode;

    @Nullable
    @Schema(description = "用户名称")
    private String sysUserName;

    @Nullable
    @Schema(description = "权限身份 ID")
    private String sysRightsId;

    @Nullable
    @Schema(description = "组织 ID")
    private String sysOrgId;

    @Nullable
    @Schema(description = "组织编码")
    private String sysOrgCode;

    @Nullable
    @Schema(description = "组织名称")
    private String sysOrgName;

    @Nullable
    @Schema(description = "角色 ID")
    private String sysRoleId;

    @Nullable
    @Schema(description = "角色编码")
    private String sysRoleCode;

    @Nullable
    @Schema(description = "角色名称")
    private String sysRoleName;

    @Nullable
    @Schema(description = "登录事件类型")
    private LoginEventTypeEnum loginEventType;

    @Nullable
    @Schema(description = "来源 IP")
    private String loginIp;

    @Nullable
    @Schema(description = "浏览器及版本")
    private String browser;

    @Nullable
    @Schema(description = "操作系统")
    private String operatingSystem;

    @Nullable
    @Schema(description = "业务返回码")
    private Integer resultCode;

    @Nullable
    @Schema(description = "结果原因")
    private LoginReasonEnum reason;

    @Nullable
    @Schema(description = "事件时间，UTC")
    private LocalDateTime loginTime;

    @Nullable
    @Schema(description = "链路 ID")
    private String traceId;
}
