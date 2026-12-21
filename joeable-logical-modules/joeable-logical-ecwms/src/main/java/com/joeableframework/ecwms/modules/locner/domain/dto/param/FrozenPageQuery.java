package com.joeableframework.ecwms.modules.locner.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "冻结记录")
public class FrozenPageQuery extends PageQuery {

    @Schema(description = "所属仓库")
    @Size(max = 32)
    private String warehouseId;

    @Schema(description = "单号查询")
    @Size(max = 80)
    private String keyword;

    @Schema(description = "冻结状态")
    private Integer locnerFrozenStatus;
}
