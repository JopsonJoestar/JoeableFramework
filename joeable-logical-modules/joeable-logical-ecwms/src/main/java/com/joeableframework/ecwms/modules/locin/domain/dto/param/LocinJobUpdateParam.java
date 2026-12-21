package com.joeableframework.ecwms.modules.locin.domain.dto.param;

import com.joeableframework.ecwms.common.enums.HandlingModeEnum;
import com.joeableframework.ecwms.common.enums.JobModeEnum;
import com.joeableframework.ecwms.common.enums.LocinTypeEnum;
import com.joeableframework.ecwms.common.enums.VehicleTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "修改入库作业")
public class LocinJobUpdateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "入库作业单主键")
    private String locinJobId;

    @NotNull
    @Schema(description = "乐观锁版本号")
    private Long version;

    @Size(max = 32)
    @Schema(description = "入库订单主键")
    private String locinOrderId;

    @Size(max = 100)
    @Schema(description = "客户订单号")
    private String customerOrderNo;

    @NotNull
    @Schema(description = "入库类型")
    private LocinTypeEnum locinType;

    @Schema(description = "预计到达时间")
    private LocalDateTime arrivingTime;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @NotNull
    @Schema(description = "是否保税")
    private Boolean bonded;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "委托人主键")
    private String entrusterId;

    @Size(max = 32)
    @Schema(description = "供应商主键")
    private String supplierId;

    @Size(max = 100)
    @Schema(description = "供应商联系人姓名")
    private String supplierContactName;

    @Size(max = 50)
    @Schema(description = "供应商联系人电话")
    private String supplierContactPhone;

    @Size(max = 100)
    @Schema(description = "提单号")
    private String billNo;

    @Size(max = 100)
    @Schema(description = "集装箱号")
    private String containerNo;

    @Size(max = 100)
    @Schema(description = "集装箱封志/封铅号")
    private String sealNo;

    @Size(max = 50)
    @Schema(description = "航班航次号")
    private String voyageNo;

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "托盘数量")
    private BigDecimal palletQty;

    @Size(max = 50)
    @Schema(description = "车牌号")
    private String vehicleNo;

    @Schema(description = "车辆类型")
    private VehicleTypeEnum vehicleType;

    @Size(max = 32)
    @Schema(description = "承运商主键")
    private String carrierId;

    @Size(max = 100)
    @Schema(description = "承运商联系人姓名")
    private String carrierContactName;

    @Size(max = 50)
    @Schema(description = "承运商联系人电话")
    private String carrierContactPhone;

    @Schema(description = "作业方式代码")
    private JobModeEnum jobMode;

    @Schema(description = "装卸方式代码")
    private HandlingModeEnum handlingMode;

    @Size(max = 32)
    @Schema(description = "装卸队主键")
    private String loadingTeamId;

    @Size(max = 32)
    @Schema(description = "叉车组主键")
    private String forkliftTeamId;

    @Size(max = 32)
    @Schema(description = "吊机服务商主键")
    private String craneProviderId;

    @Size(max = 32)
    @Schema(description = "理货公司主键")
    private String tallyCompanyId;

    @Schema(description = "实际到货时间")
    private LocalDateTime arrivedTime;

    @Schema(description = "入库扩展JSON")
    private Map<String, Object> locinExtJson;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;

    @NotEmpty
    @Schema(description = "商品明细")
    private List<@Valid @NotNull LocinJobTaskItemParam> items;
}
