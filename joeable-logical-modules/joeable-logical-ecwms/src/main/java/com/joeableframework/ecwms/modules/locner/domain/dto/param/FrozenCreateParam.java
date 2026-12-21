package com.joeableframework.ecwms.modules.locner.domain.dto.param;

import com.joeableframework.ecwms.common.enums.LocnerFrozenTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "确认冻结")
public class FrozenCreateParam {

    @Schema(description = "仓库主键")
    @NotBlank
    @Size(max = 32)
    private String warehouseId;

    @Schema(description = "同一提交及重试的唯一标识")
    @NotBlank
    @Size(max = 64)
    private String eventKey;

    @Schema(description = "冻结原因类型")
    @NotNull
    private LocnerFrozenTypeEnum locnerFrozenType;

    @Schema(description = "冻结原因说明")
    @NotBlank
    @Size(max = 500)
    private String remark;

    @Schema(description = "操作明细")
    @NotEmpty
    @Size(max = 1000)
    private List<@Valid @NotNull FrozenItemParam> items;
}
