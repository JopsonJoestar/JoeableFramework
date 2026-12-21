package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.VehicleTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "车辆信息")
public class VehicleRow extends AuditResult {

    @Schema(description = "车辆主键")
    private String vehicleId;

    @Schema(description = "版本号")
    private Long version;

    @Schema(description = "车牌号码")
    private String vehicleNo;

    @Schema(description = "车辆类型")
    private VehicleTypeEnum vehicleType;

    @Schema(description = "所属公司")
    private String companyName;

    @Schema(description = "司机姓名")
    private String driverName;

    @Schema(description = "司机证件号码")
    private String driverIdCard;

    @Schema(description = "司机联系电话")
    private String driverPhone;

    @Schema(description = "车辆重量")
    private BigDecimal vehicleWeight;

    @Schema(description = "重量单位代码")
    private String weightUnit;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;
}
