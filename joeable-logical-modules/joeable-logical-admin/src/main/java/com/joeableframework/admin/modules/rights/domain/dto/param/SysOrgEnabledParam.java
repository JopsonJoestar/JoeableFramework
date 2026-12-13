package com.joeableframework.admin.modules.rights.domain.dto.param;

import com.joeableframework.admin.common.validation.RequiredId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "启停组织")
public class SysOrgEnabledParam {

    @RequiredId
    @Schema(description = "组织 ID")
    private String sysOrgId;

    @NotNull
    @Schema(description = "是否启用")
    private Boolean enabled;
}
