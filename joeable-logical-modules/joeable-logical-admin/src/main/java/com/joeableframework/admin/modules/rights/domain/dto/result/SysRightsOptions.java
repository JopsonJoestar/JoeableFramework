package com.joeableframework.admin.modules.rights.domain.dto.result;

import com.joeableframework.datascope.authorization.DataScopeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.List;

@Value
@Schema(description = "权限身份配置")
public class SysRightsOptions {

    @Schema(description = "当前可见身份")
    List<SysRightsRow> items;

    @Schema(description = "可选组织")
    List<SysOrgRow> orgs;

    @Schema(description = "可分配角色")
    List<SysRoleRow> roles;

    @Schema(description = "当前身份最大数据范围")
    DataScopeEnum dataScope;

    @Schema(description = "当前身份额外组织编码")
    List<String> extraOrgCodes;

    @Schema(description = "目标账号允许新增范围内身份，仍需新增按钮权限")
    boolean canCreate;
}
