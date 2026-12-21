package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "计量单位分页条件")
public class UnitPageQuery extends PageQuery {

    @Size(max = 3)
    @Schema(description = "海关计量单位代码")
    private String unitCode;

    @Size(max = 50)
    @Schema(description = "单位中文名称")
    private String unitName;

    @Size(max = 100)
    @Schema(description = "单位英文名称")
    private String unitNameEn;

    @Schema(description = "单位类型")
    private UnitTypeEnum unitType;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "创建起始时间")
    private LocalDateTime createdFrom;

    @Schema(description = "创建截止时间")
    private LocalDateTime createdTo;
}
