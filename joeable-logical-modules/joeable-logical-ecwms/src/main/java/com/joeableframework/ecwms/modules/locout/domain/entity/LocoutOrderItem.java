package com.joeableframework.ecwms.modules.locout.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.LocoutOrderStatusEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@TableName(value = "w_locout_order_item")
@Schema(description = "出库订单明细表")
public class LocoutOrderItem extends CrudEntity {

    @TableId(value = "locout_order_item_id")
    @Schema(description = "出库订单明细主键")
    private String locoutOrderItemId;

    @TableField(value = "locout_order_id")
    @Schema(description = "出库订单主键")
    private String locoutOrderId;

    @TableField(value = "locout_status")
    @Schema(description = "出库订单明细下达状态")
    private LocoutOrderStatusEnum locoutStatus;

    @TableField(value = "line_no")
    @Schema(description = "行号")
    private Integer lineNo;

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

    @TableField(value = "order_piece")
    @Schema(description = "订单件数")
    private BigDecimal orderPiece;

    @TableField(value = "order_qty")
    @Schema(description = "订单数量")
    private BigDecimal orderQty;

    @TableField(value = "order_volume")
    @Schema(description = "订单体积")
    private BigDecimal orderVolume;

    @TableField(value = "order_net_weight")
    @Schema(description = "订单净重")
    private BigDecimal orderNetWeight;

    @TableField(value = "order_gross_weight")
    @Schema(description = "订单毛重")
    private BigDecimal orderGrossWeight;

    @TableField(value = "task_piece")
    @Schema(description = "累计任务件数")
    private BigDecimal taskPiece;

    @TableField(value = "task_qty")
    @Schema(description = "累计任务数量")
    private BigDecimal taskQty;

    @TableField(value = "task_volume")
    @Schema(description = "累计任务体积")
    private BigDecimal taskVolume;

    @TableField(value = "task_net_weight")
    @Schema(description = "累计任务净重")
    private BigDecimal taskNetWeight;

    @TableField(value = "task_gross_weight")
    @Schema(description = "累计任务毛重")
    private BigDecimal taskGrossWeight;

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

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
