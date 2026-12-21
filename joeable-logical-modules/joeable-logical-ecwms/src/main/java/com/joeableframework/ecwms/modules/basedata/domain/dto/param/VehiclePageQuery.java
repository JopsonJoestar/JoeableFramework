package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.ecwms.common.enums.VehicleTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Schema(description = "车辆分页查询")
public class VehiclePageQuery extends PageQuery {

    @Size(max = 50)
    @Schema(description = "车牌号码")
    private String vehicleNo;

    @Schema(description = "车辆类型")
    private VehicleTypeEnum vehicleType;

    @Size(max = 255)
    @Schema(description = "所属公司")
    private String companyName;

    @Size(max = 100)
    @Schema(description = "司机姓名")
    private String driverName;

    @Size(max = 50)
    @Schema(description = "司机联系电话")
    private String driverPhone;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "创建日期起")
    private LocalDate createStart;

    @Schema(description = "创建日期止")
    private LocalDate createEnd;
}
