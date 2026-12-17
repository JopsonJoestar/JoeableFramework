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
@TableName(value = "sys_rights_extra")
@Schema(description = "权限身份额外组织")
public class SysRightsExtra extends CrudEntity {

    @TableId(value = "sys_rights_extra_id")
    @Schema(description = "明细 ID")
    private String sysRightsExtraId;

    @TableField(value = "sys_rights_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "权限身份 ID")
    private String sysRightsId;

    @TableField(value = "sys_org_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "额外组织 ID")
    private String sysOrgId;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "额外组织编码")
    private String sysOrgCode;
}
