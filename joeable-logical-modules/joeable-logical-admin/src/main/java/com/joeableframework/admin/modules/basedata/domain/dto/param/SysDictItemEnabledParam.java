package com.joeableframework.admin.modules.basedata.domain.dto.param;

import com.joeableframework.admin.common.validation.RequiredId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "启停字典明细")
public class SysDictItemEnabledParam {

    @RequiredId
    @Schema(description = "字典明细 ID")
    private String sysDictItemId;

    @NotNull
    @Schema(description = "是否启用")
    private Boolean enabled;
}
