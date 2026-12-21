package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.ecwms.common.enums.VehicleTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "修改车辆")
public class VehicleUpdateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "车辆主键")
    private String vehicleId;

    @NotNull
    @PositiveOrZero
    @Schema(description = "版本号")
    private Long version;

    @NotBlank
    @Size(max = 50)
    @Schema(description = "车牌号码")
    private String vehicleNo;

    @NotNull
    @Schema(description = "车辆类型")
    private VehicleTypeEnum vehicleType;

    @Size(max = 255)
    @Schema(description = "所属公司")
    private String companyName;

    @Size(max = 100)
    @Schema(description = "司机姓名")
    private String driverName;

    @Size(max = 50)
    @Schema(description = "司机证件号码，编辑时省略保留原值")
    private String driverIdCard;

    @Size(max = 50)
    @Schema(description = "司机联系电话")
    private String driverPhone;

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "车辆重量")
    private BigDecimal vehicleWeight;

    @Size(max = 3)
    @Schema(description = "重量单位代码")
    private String weightUnit;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;
}
