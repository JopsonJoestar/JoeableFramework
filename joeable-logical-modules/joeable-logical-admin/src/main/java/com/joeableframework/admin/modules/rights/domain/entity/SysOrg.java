package com.joeableframework.admin.modules.rights.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.admin.common.enums.SysOrgTypeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "sys_org")
@Schema(description = "系统组织")
public class SysOrg extends CrudEntity {

    @TableId(value = "sys_org_id")
    @Schema(description = "组织 ID")
    private String sysOrgId;

    @TableField(value = "parent_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "上级 ID")
    private String parentId;

    @TableField(value = "sys_org_type", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "组织类型")
    private SysOrgTypeEnum sysOrgType;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "组织编码")
    private String sysOrgCode;

    @TableField(value = "sys_org_name")
    @Schema(description = "组织名称")
    private String sysOrgName;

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
