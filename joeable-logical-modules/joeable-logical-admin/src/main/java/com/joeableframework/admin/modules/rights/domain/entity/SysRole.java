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
@TableName(value = "sys_role")
@Schema(description = "系统角色")
public class SysRole extends CrudEntity {

    @TableId(value = "sys_role_id")
    @Schema(description = "角色 ID")
    private String sysRoleId;

    @TableField(value = "parent_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "上级 ID")
    private String parentId;

    @TableField(value = "sys_role_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "角色编码")
    private String sysRoleCode;

    @TableField(value = "sys_role_name")
    @Schema(description = "角色名称")
    private String sysRoleName;

    @TableField(value = "sort_no")
    @Schema(description = "排序号")
    private Integer sortNo;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;

    @TableField(value = "enabled")
    @Schema(description = "是否启用")
    private Boolean enabled;
}
