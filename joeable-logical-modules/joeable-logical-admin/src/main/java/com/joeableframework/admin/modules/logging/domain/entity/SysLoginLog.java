package com.joeableframework.admin.modules.logging.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.admin.common.enums.LoginEventTypeEnum;
import com.joeableframework.admin.common.enums.LoginReasonEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "sys_login_log")
@Schema(description = "系统登录日志")
public class SysLoginLog extends CrudEntity {

    @TableId(value = "sys_login_log_id")
    @Schema(description = "登录日志主键")
    private String sysLoginLogId;

    @TableField(value = "sys_user_id")
    @Schema(description = "用户 ID")
    private String sysUserId;

    @TableField(value = "sys_user_code")
    @Schema(description = "用户代码")
    private String sysUserCode;

    @TableField(value = "sys_user_name")
    @Schema(description = "用户名称")
    private String sysUserName;

    @TableField(value = "sys_rights_id")
    @Schema(description = "权限身份 ID")
    private String sysRightsId;

    @TableField(value = "sys_org_id")
    @Schema(description = "组织 ID")
    private String sysOrgId;

    @TableField(value = "sys_org_code")
    @Schema(description = "组织编码")
    private String sysOrgCode;

    @TableField(value = "sys_org_name")
    @Schema(description = "组织名称")
    private String sysOrgName;

    @TableField(value = "sys_role_id")
    @Schema(description = "角色 ID")
    private String sysRoleId;

    @TableField(value = "sys_role_code")
    @Schema(description = "角色编码")
    private String sysRoleCode;

    @TableField(value = "sys_role_name")
    @Schema(description = "角色名称")
    private String sysRoleName;

    @TableField(value = "login_event_type")
    @Schema(description = "登录事件类型")
    private LoginEventTypeEnum loginEventType;

    @TableField(value = "login_ip")
    @Schema(description = "来源 IP")
    private String loginIp;

    @TableField(value = "browser")
    @Schema(description = "浏览器及版本")
    private String browser;

    @TableField(value = "operating_system")
    @Schema(description = "操作系统")
    private String operatingSystem;

    @TableField(value = "result_code")
    @Schema(description = "业务返回码")
    private Integer resultCode;

    @TableField(value = "reason")
    @Schema(description = "结果原因")
    private LoginReasonEnum reason;

    @TableField(value = "login_time")
    @Schema(description = "事件时间，UTC")
    private LocalDateTime loginTime;

    @TableField(value = "trace_id")
    @Schema(description = "链路 ID")
    private String traceId;
}
