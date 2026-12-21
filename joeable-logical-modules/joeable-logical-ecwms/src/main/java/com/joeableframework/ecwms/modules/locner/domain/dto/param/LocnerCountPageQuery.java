package com.joeableframework.ecwms.modules.locner.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.ecwms.common.enums.LocnerCountMethodEnum;
import com.joeableframework.ecwms.common.enums.LocnerCountTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "库存盘点单分页条件")
public class LocnerCountPageQuery extends PageQuery {

    @jakarta.validation.constraints.Pattern(regexp = "FIRST|RECOUNT|DIFFERENCE")
    private String pending;

    @Size(max = 32)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @Size(max = 80)
    @Schema(description = "盘点单号")
    private String locnerCountNo;

    @Schema(description = "盘点类型")
    private LocnerCountTypeEnum locnerCountType;

    @Schema(description = "盘点方法")
    private LocnerCountMethodEnum locnerCountMethod;

    @Schema(description = "盘点状态")
    private Integer locnerCountStatus;
}
