package com.joeableframework.admin.modules.rights.domain.dto.param;

import com.joeableframework.admin.common.validation.RequiredId;
import com.joeableframework.datascope.authorization.DataScopeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "修改身份")
public class SysRightsUpdateParam {

    @RequiredId
    @Schema(description = "权限身份 ID")
    private String sysRightsId;

    @NotNull
    @Schema(description = "基础数据范围")
    private DataScopeEnum dataScope;

    @NotNull
    @Schema(description = "额外组织 ID")
    private List<@RequiredId String> extraOrgIds;
}
