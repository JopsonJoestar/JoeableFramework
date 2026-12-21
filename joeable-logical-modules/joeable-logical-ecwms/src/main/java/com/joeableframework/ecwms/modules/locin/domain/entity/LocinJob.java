package com.joeableframework.ecwms.modules.locin.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.HandlingModeEnum;
import com.joeableframework.ecwms.common.enums.JobModeEnum;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.common.enums.LocinTypeEnum;
import com.joeableframework.ecwms.common.enums.VehicleTypeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_locin_job")
@Schema(description = "入库作业单表")
public class LocinJob extends CrudEntity {

    @TableId(value = "locin_job_id")
    @Schema(description = "入库作业单主键")
    private String locinJobId;

    @TableField(value = "locin_job_no", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "入库作业号")
    private String locinJobNo;

    @TableField(value = "locin_order_id")
    @Schema(description = "入库订单主键")
    private String locinOrderId;

    @TableField(value = "locin_order_no", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "入库订单号")
    private String locinOrderNo;

    @TableField(value = "customer_order_no")
    @Schema(description = "客户订单号")
    private String customerOrderNo;

    @TableField(value = "locin_type")
    @Schema(description = "入库类型")
    private LocinTypeEnum locinType;

    @TableField(value = "locin_status")
    @Schema(description = "入库状态")
    private LocinStatusEnum locinStatus;

    @TableField(value = "arriving_time")
    @Schema(description = "预计到达时间")
    private LocalDateTime arrivingTime;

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

    @TableField(value = "supplier_id")
    @Schema(description = "供应商主键")
    private String supplierId;

    @TableField(value = "supplier_contact_name")
    @Schema(description = "供应商联系人姓名")
    private String supplierContactName;

    @TableField(value = "supplier_contact_phone")
    @Schema(description = "供应商联系人电话")
    private String supplierContactPhone;

    @TableField(value = "bill_no")
    @Schema(description = "提单号")
    private String billNo;

    @TableField(value = "container_no")
    @Schema(description = "集装箱号")
    private String containerNo;

    @TableField(value = "seal_no")
    @Schema(description = "集装箱封志/封铅号")
    private String sealNo;

    @TableField(value = "voyage_no")
    @Schema(description = "航班航次号")
    private String voyageNo;

    @TableField(value = "pallet_qty")
    @Schema(description = "托盘数量")
    private BigDecimal palletQty;

    @TableField(value = "vehicle_no")
    @Schema(description = "车牌号")
    private String vehicleNo;

    @TableField(value = "vehicle_type")
    @Schema(description = "车辆类型")
    private VehicleTypeEnum vehicleType;

    @TableField(value = "carrier_id")
    @Schema(description = "承运商主键")
    private String carrierId;

    @TableField(value = "carrier_contact_name")
    @Schema(description = "承运商联系人姓名")
    private String carrierContactName;

    @TableField(value = "carrier_contact_phone")
    @Schema(description = "承运商联系人电话")
    private String carrierContactPhone;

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

    @TableField(value = "arrived_time")
    @Schema(description = "实际到货时间")
    private LocalDateTime arrivedTime;

    @TableField(value = "put_time", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "上架完成时间")
    private LocalDateTime putTime;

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

    @TableField(value = "locin_ext_json")
    @Schema(description = "入库扩展JSON")
    private String locinExtJson;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
