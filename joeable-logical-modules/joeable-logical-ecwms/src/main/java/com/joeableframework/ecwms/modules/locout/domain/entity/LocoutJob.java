package com.joeableframework.ecwms.modules.locout.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.HandlingModeEnum;
import com.joeableframework.ecwms.common.enums.JobModeEnum;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.LocoutTypeEnum;
import com.joeableframework.ecwms.common.enums.VehicleTypeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_locout_job")
@Schema(description = "出库作业单表")
public class LocoutJob extends CrudEntity {

    @TableId(value = "locout_job_id")
    @Schema(description = "出库作业单主键")
    private String locoutJobId;

    @TableField(value = "locout_job_no", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "出库作业号")
    private String locoutJobNo;

    @TableField(value = "locout_order_id")
    @Schema(description = "出库订单主键")
    private String locoutOrderId;

    @TableField(value = "locout_order_no", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "出库订单号")
    private String locoutOrderNo;

    @TableField(value = "customer_order_no")
    @Schema(description = "客户订单号")
    private String customerOrderNo;

    @TableField(value = "locout_job_wave_id")
    @Schema(description = "出库作业波次主键")
    private String locoutJobWaveId;

    @TableField(value = "wave_order")
    @Schema(description = "波次内拣货顺序")
    private Integer waveOrder;

    @TableField(value = "sort_id")
    @Schema(description = "分货确认人主键")
    private String sortId;

    @TableField(value = "sort_time")
    @Schema(description = "分货确认时间")
    private LocalDateTime sortTime;

    @TableField(value = "locout_type")
    @Schema(description = "出库类型")
    private LocoutTypeEnum locoutType;

    @TableField(value = "locout_status")
    @Schema(description = "出库状态")
    private LocoutStatusEnum locoutStatus;

    @TableField(value = "sending_time")
    @Schema(description = "预计发货时间")
    private LocalDateTime sendingTime;

    @TableField(value = "delivering_time")
    @Schema(description = "要求交货时间")
    private LocalDateTime deliveringTime;

    @TableField(value = "warehouse_id")
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "bonded")
    @Schema(description = "是否保税")
    private Boolean bonded;

    @TableField(value = "entruster_id")
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "carrier_id")
    @Schema(description = "承运商主键")
    private String carrierId;

    @TableField(value = "carrier_contact_name")
    @Schema(description = "承运商联系人姓名")
    private String carrierContactName;

    @TableField(value = "carrier_contact_phone")
    @Schema(description = "承运商联系人电话")
    private String carrierContactPhone;

    @TableField(value = "express_code")
    @Schema(description = "快递公司代码")
    private String expressCode;

    @TableField(value = "express_no")
    @Schema(description = "快递号")
    private String expressNo;

    @TableField(value = "express_sorting_code")
    @Schema(description = "快递单三段码")
    private String expressSortingCode;

    @TableField(value = "platform_code")
    @Schema(description = "平台代码")
    private String platformCode;

    @TableField(value = "platform_name")
    @Schema(description = "平台名称")
    private String platformName;

    @TableField(value = "platform_order_no")
    @Schema(description = "平台订单号")
    private String platformOrderNo;

    @TableField(value = "customs_invt_no")
    @Schema(description = "申报清单号")
    private String customsInvtNo;

    @TableField(value = "consignee_id")
    @Schema(description = "收货方主键")
    private String consigneeId;

    @TableField(value = "consignee_name")
    @Schema(description = "收货方名称")
    private String consigneeName;

    @TableField(value = "consignee_contact_name")
    @Schema(description = "收货方联系人姓名")
    private String consigneeContactName;

    @TableField(value = "consignee_contact_phone")
    @Schema(description = "收货方联系人电话")
    private String consigneeContactPhone;

    @TableField(value = "postal_code")
    @Schema(description = "邮政编码")
    private String postalCode;

    @TableField(value = "consignee_region_code")
    @Schema(description = "收货区县代码")
    private String consigneeRegionCode;

    @TableField(value = "consignee_province")
    @Schema(description = "收货省份")
    private String consigneeProvince;

    @TableField(value = "consignee_city")
    @Schema(description = "收货城市")
    private String consigneeCity;

    @TableField(value = "consignee_district")
    @Schema(description = "收货区县")
    private String consigneeDistrict;

    @TableField(value = "consignee_address")
    @Schema(description = "收货方地址")
    private String consigneeAddress;

    @TableField(value = "consignee_country_code")
    @Schema(description = "收货目的国代码")
    private String consigneeCountryCode;

    @TableField(value = "vehicle_no")
    @Schema(description = "车牌号")
    private String vehicleNo;

    @TableField(value = "vehicle_type")
    @Schema(description = "车辆类型")
    private VehicleTypeEnum vehicleType;

    @TableField(value = "job_mode")
    @Schema(description = "作业方式代码")
    private JobModeEnum jobMode;

    @TableField(value = "handling_mode")
    @Schema(description = "装卸方式代码")
    private HandlingModeEnum handlingMode;

    @TableField(value = "loading_team_id")
    @Schema(description = "装卸队主键")
    private String loadingTeamId;

    @TableField(value = "forklift_team_id")
    @Schema(description = "叉车组主键")
    private String forkliftTeamId;

    @TableField(value = "crane_provider_id")
    @Schema(description = "吊机服务商主键")
    private String craneProviderId;

    @TableField(value = "tally_company_id")
    @Schema(description = "理货公司主键")
    private String tallyCompanyId;

    @TableField(value = "plan_time")
    @Schema(description = "任务分配时间")
    private LocalDateTime planTime;

    @TableField(value = "pick_time")
    @Schema(description = "拣货完成时间")
    private LocalDateTime pickTime;

    @TableField(value = "weigh_id")
    @Schema(description = "称重人主键")
    private String weighId;

    @TableField(value = "weigh_time")
    @Schema(description = "称重时间")
    private LocalDateTime weighTime;

    @TableField(value = "load_time")
    @Schema(description = "装车时间")
    private LocalDateTime loadTime;

    @TableField(value = "pallet_qty")
    @Schema(description = "托盘数量")
    private BigDecimal palletQty;

    @TableField(value = "express_label_print_count")
    @Schema(description = "快递单打印次数")
    private Integer expressLabelPrintCount;

    @TableField(value = "packing_list_print_count")
    @Schema(description = "装箱单打印次数")
    private Integer packingListPrintCount;

    @TableField(value = "qc_id")
    @Schema(description = "质检人主键")
    private String qcId;

    @TableField(value = "qc_time")
    @Schema(description = "质检时间")
    private LocalDateTime qcTime;

    @TableField(value = "audit_id")
    @Schema(description = "审核人主键")
    private String auditId;

    @TableField(value = "audit_time")
    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @TableField(value = "total_piece")
    @Schema(description = "合计件数")
    private BigDecimal totalPiece;

    @TableField(value = "total_qty")
    @Schema(description = "合计数量")
    private BigDecimal totalQty;

    @TableField(value = "total_volume")
    @Schema(description = "合计体积")
    private BigDecimal totalVolume;

    @TableField(value = "total_net_weight")
    @Schema(description = "合计净重")
    private BigDecimal totalNetWeight;

    @TableField(value = "total_gross_weight")
    @Schema(description = "合计毛重")
    private BigDecimal totalGrossWeight;

    @TableField(value = "piece_unit")
    @Schema(description = "件数单位代码")
    private String pieceUnit;

    @TableField(value = "qty_unit")
    @Schema(description = "数量单位代码")
    private String qtyUnit;

    @TableField(value = "volume_unit")
    @Schema(description = "体积单位代码")
    private String volumeUnit;

    @TableField(value = "weight_unit")
    @Schema(description = "重量单位代码")
    private String weightUnit;

    @TableField(value = "locout_ext_json")
    @Schema(description = "出库扩展JSON")
    private String locoutExtJson;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
