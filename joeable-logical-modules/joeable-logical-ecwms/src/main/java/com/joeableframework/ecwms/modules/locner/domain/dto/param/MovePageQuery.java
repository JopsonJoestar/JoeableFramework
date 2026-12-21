package com.joeableframework.ecwms.modules.locner.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "移仓查询")
public class MovePageQuery extends PageQuery {

    @Schema(description = "所属仓库")
    @Size(max = 32)
    private String warehouseId;

    @Schema(description = "单号查询")
    @Size(max = 80)
    private String keyword;

    @Schema(description = "仅待移仓")
    private Boolean pending;

    @Schema(description = "移仓状态")
    private Integer locnerMoveStatus;
}
