package com.joeableframework.ecwms.modules.locout.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.HandlingModeEnum;
import com.joeableframework.ecwms.common.enums.JobModeEnum;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.LocoutTypeEnum;
import com.joeableframework.ecwms.common.enums.VehicleTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@Schema(description = "出库作业基本资料、进度及明细")
public class LocoutJobDetail extends AuditResult {

    @Schema(description = "出库作业单主键")
    private String locoutJobId;

    @Schema(description = "出库作业号")
    private String locoutJobNo;

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "出库类型")
    private LocoutTypeEnum locoutType;

    @Schema(description = "是否保税")
    private Boolean bonded;

    @Schema(description = "客户订单号")
    private String customerOrderNo;

    @Schema(description = "预计发货时间")
    private LocalDateTime sendingTime;

    @Schema(description = "要求交货时间")
    private LocalDateTime deliveringTime;

    @Schema(description = "承运商主键")
    private String carrierId;

    @Schema(description = "承运商联系人姓名")
    private String carrierContactName;

    @Schema(description = "承运商联系人电话")
    private String carrierContactPhone;

    @Schema(description = "车牌号")
    private String vehicleNo;

    @Schema(description = "车辆类型")
    private VehicleTypeEnum vehicleType;

    @Schema(description = "快递公司代码")
    private String expressCode;

    @Schema(description = "快递号")
    private String expressNo;

    @Schema(description = "快递单三段码")
    private String expressSortingCode;

    @Schema(description = "平台代码")
    private String platformCode;

    @Schema(description = "平台名称")
    private String platformName;

    @Schema(description = "平台订单号")
    private String platformOrderNo;

    @Schema(description = "申报清单号")
    private String customsInvtNo;

    @Schema(description = "收货方主键")
    private String consigneeId;

    @Schema(description = "收货方名称")
    private String consigneeName;

    @Schema(description = "收货方联系人姓名")
    private String consigneeContactName;

    @Schema(description = "收货方联系人电话")
    private String consigneeContactPhone;

    @Schema(description = "邮政编码")
    private String postalCode;

    @Schema(description = "收货区县代码")
    private String consigneeRegionCode;

    @Schema(description = "收货省份")
    private String consigneeProvince;

    @Schema(description = "收货城市")
    private String consigneeCity;

    @Schema(description = "收货区县")
    private String consigneeDistrict;

    @Schema(description = "收货方地址")
    private String consigneeAddress;

    @Schema(description = "收货目的国代码")
    private String consigneeCountryCode;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "出库订单主键")
    private String locoutOrderId;

    @Schema(description = "作业方式代码")
    private JobModeEnum jobMode;

    @Schema(description = "装卸方式代码")
    private HandlingModeEnum handlingMode;

    @Schema(description = "装卸队主键")
    private String loadingTeamId;

    @Schema(description = "叉车组主键")
    private String forkliftTeamId;

    @Schema(description = "吊机服务商主键")
    private String craneProviderId;

    @Schema(description = "理货公司主键")
    private String tallyCompanyId;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "托盘数量")
    private BigDecimal palletQty;

    @Schema(description = "出库状态")
    private LocoutStatusEnum locoutStatus;

    @Schema(description = "审核人主键")
    private String auditId;

    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @Schema(description = "乐观锁版本号")
    private Long version;

    @Schema(description = "出库订单号")
    private String locoutOrderNo;

    @Schema(description = "出库作业波次主键")
    private String locoutJobWaveId;

    @Schema(description = "任务分配时间")
    private LocalDateTime planTime;

    @Schema(description = "拣货完成时间")
    private LocalDateTime pickTime;

    @Schema(description = "装车时间")
    private LocalDateTime loadTime;

    @Schema(description = "出库扩展属性")
    private Map<String, Object> locoutExtJson;

    @Schema(description = "商品明细")
    private List<LocoutJobTaskItemRow> items;

    @Schema(description = "仓库名称")
    private String warehouseName;

    @Schema(description = "委托人名称")
    private String entrusterName;

    @Schema(description = "承运商名称")
    private String carrierName;

    @Schema(description = "按主单位统计进度")
    private List<LocoutTotals> totals;

    @Schema(description = "作业附件")
    private List<LocoutAttachmentRow> attachments;

    @Schema(description = "任务明细条数")
    private Integer taskCount;

    @Schema(description = "已安排任务数")
    private Integer plannedCount;

    @Schema(description = "已拣齐任务数")
    private Integer pickedCount;
}
