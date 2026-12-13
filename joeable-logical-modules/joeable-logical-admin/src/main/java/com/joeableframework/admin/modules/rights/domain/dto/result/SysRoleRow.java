package com.joeableframework.admin.modules.rights.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "角色列表及详情")
public class SysRoleRow {

    @Schema(description = "角色 ID")
    private String sysRoleId;

    @Schema(description = "上级 ID")
    private String parentId;

    @Schema(description = "角色编码")
    private String sysRoleCode;

    @Schema(description = "角色名称")
    private String sysRoleName;

    @Schema(description = "排序号")
    private Integer sortNo;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "是否启用")
    private Boolean enabled;
}
