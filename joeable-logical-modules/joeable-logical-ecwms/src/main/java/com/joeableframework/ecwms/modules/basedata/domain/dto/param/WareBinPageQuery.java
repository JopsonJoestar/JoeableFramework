package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.ecwms.common.enums.WareBinTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "库位分页查询")
public class WareBinPageQuery extends PageQuery {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @Size(max = 50)
    @Schema(description = "库位编码")
    private String wareBinCode;

    @Size(max = 100)
    @Schema(description = "库位名称")
    private String wareBinName;

    @Size(max = 32)
    @Schema(description = "库区主键")
    private String wareZoneId;

    @Size(max = 100)
    @Schema(description = "库位条码")
    private String wareBinBarcode;

    @Schema(description = "库位类型")
    private WareBinTypeEnum wareBinType;

    @Schema(description = "是否启用")
    private Boolean enabled;
}
