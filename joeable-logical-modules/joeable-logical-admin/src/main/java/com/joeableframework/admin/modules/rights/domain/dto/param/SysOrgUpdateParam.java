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
@Schema(description = "修改组织")
public class SysOrgUpdateParam {

    @RequiredId
    @Schema(description = "组织 ID")
    private String sysOrgId;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "组织名称")
    private String sysOrgName;

    @NotNull
    @Schema(description = "排序号")
    private Integer sortNo;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;
}
