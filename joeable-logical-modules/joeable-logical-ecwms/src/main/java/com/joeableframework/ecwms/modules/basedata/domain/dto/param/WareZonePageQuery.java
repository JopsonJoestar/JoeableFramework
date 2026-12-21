package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "库区分页查询")
public class WareZonePageQuery extends PageQuery {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @Size(max = 100)
    @Schema(description = "库区编码或名称")
    private String keyword;

    @Size(max = 50)
    @Schema(description = "库区编码")
    private String wareZoneCode;

    @Size(max = 100)
    @Schema(description = "库区名称")
    private String wareZoneName;

    @Schema(description = "是否启用")
    private Boolean enabled;
}
