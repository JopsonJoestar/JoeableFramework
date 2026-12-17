package com.joeableframework.admin.modules.rights.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "sys_role_auth")
@Schema(description = "角色资源授权")
public class SysRoleAuth extends CrudEntity {

    @TableId(value = "sys_role_auth_id")
    @Schema(description = "角色授权 ID")
    private String sysRoleAuthId;

    @TableField(value = "sys_role_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "角色 ID")
    private String sysRoleId;

    @TableField(value = "sys_role_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "被授权角色编码")
    private String sysRoleCode;

    @TableField(value = "sys_res_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "资源 ID")
    private String sysResId;
}
