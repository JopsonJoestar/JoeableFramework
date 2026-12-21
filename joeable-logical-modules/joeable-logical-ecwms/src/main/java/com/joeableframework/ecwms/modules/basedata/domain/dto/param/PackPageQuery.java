package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "包装分页查询")
public class PackPageQuery extends PageQuery {

    @Schema(description = "包装名称")
    @Size(max = 100)
    private String packName;

    @Schema(description = "主单位")
    @Size(max = 3)
    private String mainUnit;

    @Schema(description = "是否启用")
    private Boolean enabled;
}
