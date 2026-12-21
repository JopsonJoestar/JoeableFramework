package com.joeableframework.ecwms.modules.locner.domain.dto.param;

import com.joeableframework.ecwms.common.enums.LocnerMoveTypeEnum;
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
@Schema(description = "修改移仓计划")
public class MoveUpdateParam {

    @Schema(description = "移仓单主键")
    @NotBlank
    @Size(max = 32)
    private String locnerMoveId;

    @Schema(description = "版本号")
    @NotNull
    private Long version;

    @Schema(description = "仓库主键")
    @NotBlank
    @Size(max = 32)
    private String warehouseId;

    @Schema(description = "移仓类型")
    @NotNull
    private LocnerMoveTypeEnum locnerMoveType;

    @Schema(description = "备注")
    @Size(max = 500)
    private String remark;

    @Schema(description = "操作明细")
    @NotEmpty
    @Size(max = 1000)
    private List<@Valid @NotNull MovePlanParam> items;
}
