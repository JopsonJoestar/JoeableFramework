package com.joeableframework.ecwms.modules.locout.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.LocoutOrderStatusEnum;
import com.joeableframework.ecwms.common.enums.LocoutTypeEnum;
import com.joeableframework.ecwms.common.enums.VehicleTypeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_locout_order")
@Schema(description = "出库订单表")
public class LocoutOrder extends CrudEntity {

    @TableId(value = "locout_order_id")
    @Schema(description = "出库订单主键")
    private String locoutOrderId;

    @TableField(value = "locout_order_no", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "出库订单号")
    private String locoutOrderNo;

    @TableField(value = "customer_order_no")
    @Schema(description = "客户订单号")
    private String customerOrderNo;

    @TableField(value = "locout_type")
    @Schema(description = "出库类型")
    private LocoutTypeEnum locoutType;

    @TableField(value = "locout_status")
    @Schema(description = "出库订单下达状态")
    private LocoutOrderStatusEnum locoutStatus;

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

    @TableField(value = "return_locin_order_id")
    @Schema(description = "退供应商时的原入库订单")
    private String returnLocinOrderId;

    @TableField(value = "return_reason")
    @Schema(description = "退货原因")
    private String returnReason;

    @TableField(value = "audit_id")
    @Schema(description = "审核人主键")
    private String auditId;

    @TableField(value = "audit_time")
    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @TableField(value = "locout_ext_json")
    @Schema(description = "出库扩展JSON")
    private String locoutExtJson;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
