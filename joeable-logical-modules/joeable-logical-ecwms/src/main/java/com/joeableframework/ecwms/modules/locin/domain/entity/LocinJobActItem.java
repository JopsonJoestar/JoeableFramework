package com.joeableframework.ecwms.modules.locin.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_locin_job_act_item")
@Schema(description = "入库作业登记明细表")
public class LocinJobActItem extends CrudEntity {

    @TableId(value = "locin_job_act_item_id")
    @Schema(description = "入库作业登记明细主键")
    private String locinJobActItemId;

    @TableField(value = "locin_job_id")
    @Schema(description = "入库作业单主键")
    private String locinJobId;

    @TableField(value = "locin_job_task_item_id")
    @Schema(description = "入库作业任务明细主键")
    private String locinJobTaskItemId;

    @TableField(value = "locin_status")
    @Schema(description = "入库状态")
    private LocinStatusEnum locinStatus;

    @TableField(value = "sku_id")
    @Schema(description = "商品主键")
    private String skuId;

    @TableField(value = "entruster_id")
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "shipper_id")
    @Schema(description = "货主主键")
    private String shipperId;

    @TableField(value = "supplier_id")
    @Schema(description = "供应商主键")
    private String supplierId;

    @TableField(value = "batch_no")
    @Schema(description = "批次号")
    private String batchNo;

    @TableField(value = "pallet_no")
    @Schema(description = "托盘号")
    private String palletNo;

    @TableField(value = "production_date")
    @Schema(description = "生产日期")
    private LocalDate productionDate;

    @TableField(value = "expiry_date")
    @Schema(description = "到期日期")
    private LocalDate expiryDate;

    @TableField(value = "country_code")
    @Schema(description = "实际原产国代码")
    private String countryCode;

    @TableField(value = "qc_status")
    @Schema(description = "质检状态代码")
    private QcStatusEnum qcStatus;

    @TableField(value = "pallet_total_weight")
    @Schema(description = "整托总重量")
    private BigDecimal palletTotalWeight;

    @TableField(value = "act_piece")
    @Schema(description = "登记件数")
    private BigDecimal actPiece;

    @TableField(value = "act_qty")
    @Schema(description = "登记数量")
    private BigDecimal actQty;

    @TableField(value = "act_volume")
    @Schema(description = "登记体积")
    private BigDecimal actVolume;

    @TableField(value = "act_net_weight")
    @Schema(description = "登记净重")
    private BigDecimal actNetWeight;

    @TableField(value = "act_gross_weight")
    @Schema(description = "登记毛重")
    private BigDecimal actGrossWeight;

    @TableField(value = "plan_piece")
    @Schema(description = "累计计划件数")
    private BigDecimal planPiece;

    @TableField(value = "plan_qty")
    @Schema(description = "累计计划数量")
    private BigDecimal planQty;

    @TableField(value = "plan_volume")
    @Schema(description = "累计计划体积")
    private BigDecimal planVolume;

    @TableField(value = "plan_net_weight")
    @Schema(description = "累计计划净重")
    private BigDecimal planNetWeight;

    @TableField(value = "plan_gross_weight")
    @Schema(description = "累计计划毛重")
    private BigDecimal planGrossWeight;

    @TableField(value = "put_piece")
    @Schema(description = "累计上架件数")
    private BigDecimal putPiece;

    @TableField(value = "put_qty")
    @Schema(description = "累计上架数量")
    private BigDecimal putQty;

    @TableField(value = "put_volume")
    @Schema(description = "累计上架体积")
    private BigDecimal putVolume;

    @TableField(value = "put_net_weight")
    @Schema(description = "累计上架净重")
    private BigDecimal putNetWeight;

    @TableField(value = "put_gross_weight")
    @Schema(description = "累计上架毛重")
    private BigDecimal putGrossWeight;

    @TableField(value = "pack_id")
    @Schema(description = "包装主键")
    private String packId;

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

    @TableField(value = "pack_snapshot")
    @Schema(description = "包装层级及单位换算快照")
    private String packSnapshot;

    @TableField(value = "price")
    @Schema(description = "单价")
    private BigDecimal price;

    @TableField(value = "currency_code")
    @Schema(description = "币别代码")
    private String currencyCode;

    @TableField(value = "total_amount")
    @Schema(description = "总金额")
    private BigDecimal totalAmount;

    @TableField(value = "ware_bin_id")
    @Schema(description = "实际收货库位主键")
    private String wareBinId;

    @TableField(value = "ware_bin_code")
    @Schema(description = "收货库位编码快照")
    private String wareBinCode;

    @TableField(value = "receiver_id")
    @Schema(description = "收货人主键")
    private String receiverId;

    @TableField(value = "receive_time")
    @Schema(description = "收货时间")
    private LocalDateTime receiveTime;

    @TableField(value = "qc_id")
    @Schema(description = "质检人主键")
    private String qcId;

    @TableField(value = "qc_time")
    @Schema(description = "质检时间")
    private LocalDateTime qcTime;

    @TableField(value = "item_ext_json")
    @Schema(description = "明细扩展JSON")
    private String itemExtJson;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "act_area")
    @Schema(description = "实际收货面积")
    private BigDecimal actArea;

    @TableField(value = "plan_area")
    @Schema(description = "累计计划面积")
    private BigDecimal planArea;

    @TableField(value = "put_area")
    @Schema(description = "累计上架面积")
    private BigDecimal putArea;

    @TableField(value = "area_unit")
    @Schema(description = "面积单位代码")
    private String areaUnit;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
