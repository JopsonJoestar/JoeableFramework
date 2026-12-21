package com.joeableframework.ecwms.modules.locner.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.LocnerCountMethodEnum;
import com.joeableframework.ecwms.common.enums.LocnerCountStatusEnum;
import com.joeableframework.ecwms.common.enums.LocnerCountTypeEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_locner_count")
@Schema(description = "库存盘点表")
public class LocnerCount extends CrudEntity {

    @TableId(value = "locner_count_id")
    @Schema(description = "库存盘点主键")
    private String locnerCountId;

    @TableField(value = "locner_count_no")
    @Schema(description = "盘点单号")
    private String locnerCountNo;

    @TableField(value = "locner_count_type")
    @Schema(description = "库存盘点类型代码")
    private LocnerCountTypeEnum locnerCountType;

    @TableField(value = "locner_count_status")
    @Schema(description = "库存盘点状态")
    private LocnerCountStatusEnum locnerCountStatus;

    @TableField(value = "warehouse_id")
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "freeze_scope")
    @Schema(description = "冻结盘点范围")
    private Boolean freezeScope;

    @TableField(value = "parent_count_id")
    @Schema(description = "复盘关联原单")
    private String parentCountId;

    @TableField(value = "counter_id")
    @Schema(description = "盘点任务领取人")
    private String counterId;

    @TableField(value = "batch_no")
    @Schema(description = "盘点批次号")
    private String batchNo;

    @TableField(value = "pallet_no")
    @Schema(description = "盘点托盘号")
    private String palletNo;

    @TableField(value = "qc_status")
    @Schema(description = "盘点品质")
    private QcStatusEnum qcStatus;

    @TableField(value = "event_start_time")
    @Schema(description = "异动起始时间")
    private LocalDateTime eventStartTime;

    @TableField(value = "event_end_time")
    @Schema(description = "异动截止时间")
    private LocalDateTime eventEndTime;

    @TableField(value = "settle_key")
    @Schema(description = "结算执行键")
    private String settleKey;

    @TableField(value = "settle_hash")
    @Schema(description = "结算请求摘要")
    private String settleHash;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "entruster_id")
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "shipper_id")
    @Schema(description = "货主主键")
    private String shipperId;

    @TableField(value = "supplier_id")
    @Schema(description = "供应商主键")
    private String supplierId;

    @TableField(value = "locner_count_method")
    @Schema(description = "盘点方法")
    private LocnerCountMethodEnum locnerCountMethod;

    @TableField(value = "ware_zone_id")
    @Schema(description = "库区主键")
    private String wareZoneId;

    @TableField(value = "ware_bin_id")
    @Schema(description = "库位主键")
    private String wareBinId;

    @TableField(value = "sku_id")
    @Schema(description = "商品主键")
    private String skuId;

    @TableField(value = "put_start_time")
    @Schema(description = "上架时间起")
    private LocalDateTime putStartTime;

    @TableField(value = "put_end_time")
    @Schema(description = "上架时间止")
    private LocalDateTime putEndTime;

    @TableField(value = "planned_time")
    @Schema(description = "盘点基准时间")
    private LocalDateTime plannedTime;

    @TableField(value = "audit_id")
    @Schema(description = "审核人主键")
    private String auditId;

    @TableField(value = "audit_time")
    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
