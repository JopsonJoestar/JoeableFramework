package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "仓库分页查询")
public class WarehousePageQuery extends PageQuery {

    @Size(max = 32)
    @Schema(description = "所属组织主键")
    private String sysOrgId;

    @Size(max = 50)
    @Schema(description = "仓库编码")
    private String warehouseCode;

    @Size(max = 100)
    @Schema(description = "仓库名称")
    private String warehouseName;

    @Schema(description = "是否启用")
    private Boolean enabled;
}
