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
@TableName(value = "w_locin_job_task_item")
@Schema(description = "入库作业任务明细表")
public class LocinJobTaskItem extends CrudEntity {

    @TableId(value = "locin_job_task_item_id")
    @Schema(description = "入库作业任务明细主键")
    private String locinJobTaskItemId;

    @TableField(value = "locin_job_id")
    @Schema(description = "入库作业单主键")
    private String locinJobId;

    @TableField(value = "locin_order_item_id")
    @Schema(description = "入库订单明细主键")
    private String locinOrderItemId;

    @TableField(value = "line_no")
    @Schema(description = "行号")
    private Integer lineNo;

    @TableField(value = "locin_status")
    @Schema(description = "入库状态")
    private LocinStatusEnum locinStatus;

    @TableField(value = "entruster_id")
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "shipper_id")
    @Schema(description = "货主主键")
    private String shipperId;

    @TableField(value = "supplier_id")
    @Schema(description = "供应商主键")
    private String supplierId;

    @TableField(value = "sku_id")
    @Schema(description = "商品主键")
    private String skuId;

    @TableField(value = "sku_code")
    @Schema(description = "商品代码快照")
    private String skuCode;

    @TableField(value = "customer_sku_code")
    @Schema(description = "客户商品代码快照")
    private String customerSkuCode;

    @TableField(value = "sku_name")
    @Schema(description = "商品名称快照")
    private String skuName;

    @TableField(value = "sku_spec")
    @Schema(description = "商品规格快照")
    private String skuSpec;

    @TableField(value = "sku_model")
    @Schema(description = "商品型号快照")
    private String skuModel;

    @TableField(value = "barcode")
    @Schema(description = "商品条码快照")
    private String barcode;

    @TableField(value = "hs_code")
    @Schema(description = "HS编码快照")
    private String hsCode;

    @TableField(value = "customs_record_no")
    @Schema(description = "商品备案号快照")
    private String customsRecordNo;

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

    @TableField(value = "task_piece")
    @Schema(description = "任务件数")
    private BigDecimal taskPiece;

    @TableField(value = "task_qty")
    @Schema(description = "任务数量")
    private BigDecimal taskQty;

    @TableField(value = "task_volume")
    @Schema(description = "任务体积")
    private BigDecimal taskVolume;

    @TableField(value = "task_net_weight")
    @Schema(description = "任务净重")
    private BigDecimal taskNetWeight;

    @TableField(value = "task_gross_weight")
    @Schema(description = "任务毛重")
    private BigDecimal taskGrossWeight;

    @TableField(value = "act_piece")
    @Schema(description = "累计登记件数")
    private BigDecimal actPiece;

    @TableField(value = "act_qty")
    @Schema(description = "累计登记数量")
    private BigDecimal actQty;

    @TableField(value = "act_volume")
    @Schema(description = "累计登记体积")
    private BigDecimal actVolume;

    @TableField(value = "act_net_weight")
    @Schema(description = "累计登记净重")
    private BigDecimal actNetWeight;

    @TableField(value = "act_gross_weight")
    @Schema(description = "累计登记毛重")
    private BigDecimal actGrossWeight;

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

    @TableField(value = "plan_ware_bin_id")
    @Schema(description = "计划库位主键")
    private String planWareBinId;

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

    @TableField(value = "sku_ext_json")
    @Schema(description = "商品扩展快照")
    private String skuExtJson;

    @TableField(value = "item_ext_json")
    @Schema(description = "明细扩展JSON")
    private String itemExtJson;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "forced")
    @Schema(description = "是否强制完成收货")
    private Boolean forced;

    @TableField(value = "force_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "强制完成人主键")
    private String forceId;

    @TableField(value = "force_time", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "强制完成时间")
    private LocalDateTime forceTime;

    @TableField(value = "short_qty")
    @Schema(description = "强制结清的短收数量")
    private BigDecimal shortQty;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
