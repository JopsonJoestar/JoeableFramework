package com.joeableframework.admin.modules.rights.domain.dto.param;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.joeableframework.admin.common.validation.RequiredId;
import com.joeableframework.datascope.authorization.DataScopeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "新增身份")
public class SysRightsCreateParam {

    @RequiredId
    @Schema(description = "用户 ID")
    private String sysUserId;

    @RequiredId
    @Schema(description = "组织 ID")
    private String sysOrgId;

    @RequiredId
    @Schema(description = "角色 ID")
    private String sysRoleId;

    @JsonSetter(nulls = Nulls.FAIL)
    @Schema(description = "是否启用", defaultValue = "true")
    private Boolean enabled;

    @NotNull
    @Schema(description = "基础数据范围")
    private DataScopeEnum dataScope;

    @JsonSetter(nulls = Nulls.FAIL)
    @Schema(description = "额外组织 ID", defaultValue = "[]")
    private List<@RequiredId String> extraOrgIds;
}
