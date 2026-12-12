package com.joeableframework.admin.modules.rights.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "sys_user")
@Schema(description = "系统用户")
public class SysUser extends CrudEntity {

    @TableId(value = "sys_user_id")
    @Schema(description = "用户 ID")
    private String sysUserId;

    @TableField(value = "sys_user_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "登录账号")
    private String sysUserCode;

    @TableField(value = "sys_user_name")
    @Schema(description = "显示名称")
    private String sysUserName;

    @JsonIgnore
    @TableField(value = "sys_user_pwd", select = false, updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "登录密码散列", hidden = true)
    private String sysUserPwd;

    @TableField(value = "enabled")
    @Schema(description = "是否启用")
    private Boolean enabled;

    @TableField(value = "sys_user_mobile")
    @Schema(description = "手机号")
    private String sysUserMobile;

    @TableField(value = "sys_user_email")
    @Schema(description = "邮箱")
    private String sysUserEmail;

    @TableField(value = "avatar_file_id")
    @Schema(description = "头像文件 ID")
    private String avatarFileId;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;

    @TableField(value = "last_login_time")
    @Schema(description = "最近成功登录时间")
    private LocalDateTime lastLoginTime;

    @TableField(value = "last_login_ip")
    @Schema(description = "最近成功登录 IP")
    private String lastLoginIp;

    @TableField(value = "login_fail_count")
    @Schema(description = "当前窗口内的连续登录失败次数")
    private Integer loginFailCount;

    @TableField(value = "login_fail_start")
    @Schema(description = "当前失败计数窗口的起点")
    private LocalDateTime loginFailStart;

    @TableField(value = "login_locked_until")
    @Schema(description = "登录锁定截止时间")
    private LocalDateTime loginLockedUntil;
}
