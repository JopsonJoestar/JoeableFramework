package com.joeableframework.ecwms.modules.pda.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

@Value
@Schema(description = "装车车辆核对")
public class PdaVehicle {

    @Schema(description = "车牌号")
    String vehicleNo;

    @Schema(description = "司机姓名")
    String driverName;
}
