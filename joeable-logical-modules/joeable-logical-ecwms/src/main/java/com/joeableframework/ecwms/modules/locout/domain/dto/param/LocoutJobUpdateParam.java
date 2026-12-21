package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import com.joeableframework.ecwms.common.enums.HandlingModeEnum;
import com.joeableframework.ecwms.common.enums.JobModeEnum;
import com.joeableframework.ecwms.common.enums.LocoutTypeEnum;
import com.joeableframework.ecwms.common.enums.VehicleTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@Schema(description = "修改出库作业")
public class LocoutJobUpdateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "出库作业单主键")
    private String locoutJobId;

    @NotNull
    @Schema(description = "乐观锁版本号")
    private Long version;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "委托人主键")
    private String entrusterId;

    @NotNull
    @Schema(description = "出库类型")
    private LocoutTypeEnum locoutType;

    @NotNull
    @Schema(description = "是否保税")
    private Boolean bonded;

    @Size(max = 100)
    @Schema(description = "客户订单号")
    private String customerOrderNo;

    @Schema(description = "预计发货时间")
    private LocalDateTime sendingTime;

    @Schema(description = "要求交货时间")
    private LocalDateTime deliveringTime;

    @Size(max = 32)
    @Schema(description = "承运商主键")
    private String carrierId;

    @Size(max = 100)
    @Schema(description = "承运商联系人姓名")
    private String carrierContactName;

    @Size(max = 50)
    @Schema(description = "承运商联系人电话")
    private String carrierContactPhone;

    @Size(max = 50)
    @Schema(description = "车牌号")
    private String vehicleNo;

    @Schema(description = "车辆类型")
    private VehicleTypeEnum vehicleType;

    @Size(max = 30)
    @Schema(description = "快递公司代码")
    private String expressCode;

    @Size(max = 100)
    @Schema(description = "快递号")
    private String expressNo;

    @Size(max = 100)
    @Schema(description = "快递单三段码")
    private String expressSortingCode;

    @Size(max = 50)
    @Schema(description = "平台代码")
    private String platformCode;

    @Size(max = 100)
    @Schema(description = "平台名称")
    private String platformName;

    @Size(max = 100)
    @Schema(description = "平台订单号")
    private String platformOrderNo;

    @Size(max = 100)
    @Schema(description = "申报清单号")
    private String customsInvtNo;

    @Size(max = 32)
    @Schema(description = "收货方主键")
    private String consigneeId;

    @Size(max = 255)
    @Schema(description = "收货方名称")
    private String consigneeName;

    @Size(max = 100)
    @Schema(description = "收货方联系人姓名")
    private String consigneeContactName;

    @Size(max = 50)
    @Schema(description = "收货方联系人电话")
    private String consigneeContactPhone;

    @Size(max = 20)
    @Schema(description = "邮政编码")
    private String postalCode;

    @Size(max = 6)
    @Schema(description = "收货区县代码")
    private String consigneeRegionCode;

    @Size(max = 100)
    @Schema(description = "收货省份")
    private String consigneeProvince;

    @Size(max = 100)
    @Schema(description = "收货城市")
    private String consigneeCity;

    @Size(max = 100)
    @Schema(description = "收货区县")
    private String consigneeDistrict;

    @Size(max = 500)
    @Schema(description = "收货方地址")
    private String consigneeAddress;

    @Size(max = 3)
    @Schema(description = "收货目的国代码")
    private String consigneeCountryCode;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;

    @Size(max = 32)
    @Schema(description = "出库订单主键")
    private String locoutOrderId;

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

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "托盘数量")
    private BigDecimal palletQty;

    @Schema(description = "出库扩展属性")
    private Map<String, Object> locoutExtJson;

    @NotEmpty
    @Schema(description = "商品明细")
    private List<@Valid @NotNull LocoutJobTaskItemParam> items;
}
