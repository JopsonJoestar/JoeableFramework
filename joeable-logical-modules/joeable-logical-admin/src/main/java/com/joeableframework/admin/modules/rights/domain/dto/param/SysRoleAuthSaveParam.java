package com.joeableframework.admin.modules.rights.domain.dto.param;

import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.validation.RequiredId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "保存角色授权")
public class SysRoleAuthSaveParam {

    @RequiredId
    @Schema(description = "角色 ID")
    private String sysRoleId;

    @NotNull
    @Schema(description = "资源树编码")
    private SysResTreeEnum treeCode;

    @NotNull
    @Schema(description = "已选资源 ID")
    private List<@RequiredId String> sysResIds;
}
