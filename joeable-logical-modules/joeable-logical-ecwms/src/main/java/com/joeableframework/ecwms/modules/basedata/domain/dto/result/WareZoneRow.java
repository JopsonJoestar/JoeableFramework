package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.WareZoneModeEnum;
import com.joeableframework.ecwms.common.enums.WareZoneTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "库区资料")
public class WareZoneRow extends AuditResult {

    @Schema(description = "库区主键")
    private String wareZoneId;

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "库区编码")
    private String wareZoneCode;

    @Schema(description = "库区名称")
    private String wareZoneName;

    @Schema(description = "库区属性")
    private WareZoneModeEnum wareZoneMode;

    @Schema(description = "库区类型")
    private WareZoneTypeEnum wareZoneType;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "版本号")
    private Long version;
}
