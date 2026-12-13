package com.joeableframework.admin.modules.rights.domain.dto.param;

import com.joeableframework.admin.common.validation.RequiredId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "修改角色")
public class SysRoleUpdateParam {

    @RequiredId
    @Schema(description = "角色 ID")
    private String sysRoleId;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "角色名称")
    private String sysRoleName;

    @NotNull
    @Schema(description = "排序号")
    private Integer sortNo;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;

    @RequiredId
    @Schema(description = "上级 ID")
    private String parentId;
}
