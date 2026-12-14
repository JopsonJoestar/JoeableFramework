package com.joeableframework.admin.modules.basedata.domain.dto.param;

import com.joeableframework.admin.common.validation.RequiredId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "启停字典")
public class SysDictEnabledParam {

    @RequiredId
    @Schema(description = "字典 ID")
    private String sysDictId;

    @NotNull
    @Schema(description = "是否启用")
    private Boolean enabled;
}
