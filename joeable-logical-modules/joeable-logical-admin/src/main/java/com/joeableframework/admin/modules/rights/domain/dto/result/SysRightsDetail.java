package com.joeableframework.admin.modules.rights.domain.dto.result;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "权限身份详情")
public class SysRightsDetail {

    @Schema(description = "权限身份 ID")
    private String sysRightsId;

    @JsonIgnore
    @Schema(hidden = true)
    private String dataScopeCode;

    @Schema(description = "用户 ID")
    private String sysUserId;

    @Schema(description = "用户代码")
    private String sysUserCode;

    @Schema(description = "用户名称")
    private String sysUserName;

    @Schema(description = "角色 ID")
    private String sysRoleId;

    @Schema(description = "角色编码")
    private String sysRoleCode;

    @Schema(description = "角色名称")
    private String sysRoleName;

    @Schema(description = "组织 ID")
    private String sysOrgId;

    @Schema(description = "组织编码")
    private String sysOrgCode;

    @Schema(description = "组织名称")
    private String sysOrgName;
}
