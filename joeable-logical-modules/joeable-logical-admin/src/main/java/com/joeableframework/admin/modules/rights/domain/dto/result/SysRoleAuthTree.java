package com.joeableframework.admin.modules.rights.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.List;

@Value
@Schema(description = "角色资源授权树")
public class SysRoleAuthTree {

    @Schema(description = "可见资源")
    List<SysResNode> children;

    @Schema(description = "已授权资源")
    List<String> grantedIds;

    @Schema(description = "可新增授权的资源")
    List<String> selectableIds;
}
