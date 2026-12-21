package com.joeableframework.ecwms.modules.locout.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.LoadSelectionEnum;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.VehicleTypeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_locout_load")
@Schema(description = "出库装车表")
public class LocoutLoad extends CrudEntity {

    @TableId(value = "locout_load_id")
    @Schema(description = "出库装车主键")
    private String locoutLoadId;

    @TableField(value = "locout_load_no", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "出库装车单号")
    private String locoutLoadNo;

    @TableField(value = "locout_status")
    @Schema(description = "装车单状态，限-100、0、70")
    private LocoutStatusEnum locoutStatus;

    @TableField(value = "selection_mode")
    @Schema(description = "装车挑选模式")
    private LoadSelectionEnum selectionMode;

    @TableField(value = "warehouse_id")
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "carrier_id")
    @Schema(description = "承运商主键")
    private String carrierId;

    @TableField(value = "carrier_contact_name")
    @Schema(description = "承运商联系人姓名")
    private String carrierContactName;

    @TableField(value = "carrier_contact_phone")
    @Schema(description = "承运商联系人电话")
    private String carrierContactPhone;

    @TableField(value = "vehicle_id")
    @Schema(description = "车辆主键")
    private String vehicleId;

    @TableField(value = "vehicle_no")
    @Schema(description = "车牌号")
    private String vehicleNo;

    @TableField(value = "vehicle_type")
    @Schema(description = "车辆类型")
    private VehicleTypeEnum vehicleType;

    @TableField(value = "driver_name")
    @Schema(description = "司机姓名")
    private String driverName;

    @TableField(value = "driver_phone")
    @Schema(description = "司机电话")
    private String driverPhone;

    @TableField(value = "confirm_id")
    @Schema(description = "装车确认人主键")
    private String confirmId;

    @TableField(value = "load_time")
    @Schema(description = "实际装车出库时间")
    private LocalDateTime loadTime;

    @TableField(value = "event_key")
    @Schema(description = "业务执行键")
    private String eventKey;

    @TableField(value = "request_hash")
    @Schema(description = "业务请求摘要")
    private String requestHash;

    @TableField(value = "stock_event_id")
    @Schema(description = "库存变动记录主键")
    private String stockEventId;

    @TableField(value = "total_piece")
    @Schema(description = "实装合计件数")
    private BigDecimal totalPiece;

    @TableField(value = "total_qty")
    @Schema(description = "实装合计数量")
    private BigDecimal totalQty;

    @TableField(value = "total_volume")
    @Schema(description = "实装合计体积")
    private BigDecimal totalVolume;

    @TableField(value = "total_net_weight")
    @Schema(description = "实装合计净重")
    private BigDecimal totalNetWeight;

    @TableField(value = "total_gross_weight")
    @Schema(description = "实装合计毛重")
    private BigDecimal totalGrossWeight;

    @TableField(value = "pallet_qty")
    @Schema(description = "托盘数量")
    private BigDecimal palletQty;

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

    @TableField(value = "load_ext_json")
    @Schema(description = "装车扩展JSON")
    private String loadExtJson;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
