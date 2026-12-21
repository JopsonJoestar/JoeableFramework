package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.ecwms.common.enums.WareZoneModeEnum;
import com.joeableframework.ecwms.common.enums.WareZoneTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "修改库区")
public class WareZoneUpdateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "库区主键")
    private String wareZoneId;

    @NotNull
    @PositiveOrZero
    @Schema(description = "版本号")
    private Long version;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @NotBlank
    @Size(max = 50)
    @Schema(description = "库区编码")
    private String wareZoneCode;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "库区名称")
    private String wareZoneName;

    @NotNull
    @Schema(description = "库区属性")
    private WareZoneModeEnum wareZoneMode;

    @NotNull
    @Schema(description = "库区类型")
    private WareZoneTypeEnum wareZoneType;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;
}
