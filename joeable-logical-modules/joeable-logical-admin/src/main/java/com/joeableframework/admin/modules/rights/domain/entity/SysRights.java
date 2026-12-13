package com.joeableframework.admin.modules.rights.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.datascope.authorization.DataScopeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "sys_rights")
@Schema(description = "系统权限身份")
public class SysRights extends CrudEntity {

    @TableId(value = "sys_rights_id")
    @Schema(description = "权限身份 ID")
    private String sysRightsId;

    @TableField(value = "sys_user_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "用户 ID")
    private String sysUserId;

    @TableField(value = "sys_org_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "所属组织 ID")
    private String sysOrgId;

    @TableField(value = "sys_role_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "角色 ID")
    private String sysRoleId;

    @TableField(value = "data_scope")
    @Schema(description = "基础数据范围编码")
    private DataScopeEnum dataScope;

    @TableField(value = "enabled")
    @Schema(description = "是否启用")
    private Boolean enabled;
}
