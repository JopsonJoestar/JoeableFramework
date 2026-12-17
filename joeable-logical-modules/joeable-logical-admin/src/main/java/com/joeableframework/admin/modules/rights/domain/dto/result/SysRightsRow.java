package com.joeableframework.admin.modules.rights.domain.dto.result;

import com.joeableframework.datascope.authorization.DataScopeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "用户权限身份")
public class SysRightsRow {

    @Schema(description = "权限身份 ID")
    private String sysRightsId;

    @Schema(description = "用户 ID")
    private String sysUserId;

    @Schema(description = "组织 ID")
    private String sysOrgId;

    @Schema(description = "角色 ID")
    private String sysRoleId;

    @Schema(description = "基础数据范围")
    private DataScopeEnum dataScope;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "额外组织 ID")
    private List<String> extraOrgIds;

    @Schema(description = "组织名称")
    private String sysOrgName;

    @Schema(description = "角色名称")
    private String sysRoleName;

    @Schema(description = "当前身份可维护，仍需对应的按钮权限")
    private boolean manageable;

    @Schema(description = "只读原因")
    private String readOnlyReason;
}
