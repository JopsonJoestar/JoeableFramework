package com.joeableframework.ecwms.modules.stock.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.ExpiryTypeEnum;
import com.joeableframework.mybatisplus.entity.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_stock_origin")
@Schema(description = "库存来源表")
public class StockOrigin extends BaseEntity {

    @TableId(value = "stock_origin_id")
    @Schema(description = "库存来源主键")
    private String stockOriginId;

    @TableField(value = "locin_job_act_item_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "入库作业登记明细主键")
    private String locinJobActItemId;

    @TableField(value = "locner_count_item_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "库存盘点明细主键")
    private String locnerCountItemId;

    @TableField(value = "warehouse_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "entruster_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "shipper_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "货主主键")
    private String shipperId;

    @TableField(value = "supplier_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "供应商主键")
    private String supplierId;

    @TableField(value = "sku_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "商品主键")
    private String skuId;

    @TableField(value = "sku_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "商品代码快照")
    private String skuCode;

    @TableField(value = "customer_sku_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "客户商品代码快照")
    private String customerSkuCode;

    @TableField(value = "sku_name", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "商品名称快照")
    private String skuName;

    @TableField(value = "sku_spec", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "商品规格快照")
    private String skuSpec;

    @TableField(value = "sku_model", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "商品型号快照")
    private String skuModel;

    @TableField(value = "barcode", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "商品条码快照")
    private String barcode;

    @TableField(value = "hs_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "HS编码快照")
    private String hsCode;

    @TableField(value = "customs_record_no", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "商品备案号快照")
    private String customsRecordNo;

    @TableField(value = "batch_no", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "批次号")
    private String batchNo;

    @TableField(value = "production_date", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "生产日期")
    private LocalDate productionDate;

    @TableField(value = "expiry_date", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "到期日期")
    private LocalDate expiryDate;

    @TableField(value = "country_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "实际原产国代码")
    private String countryCode;

    @TableField(value = "bonded", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "是否保税")
    private Boolean bonded;

    @TableField(value = "record_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "仓库备案代码快照")
    private String recordCode;

    @TableField(value = "customs_ems_no", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "海关账册号快照")
    private String customsEmsNo;

    @TableField(value = "pack_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "包装主键")
    private String packId;

    @TableField(value = "piece_unit", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "件数单位代码")
    private String pieceUnit;

    @TableField(value = "qty_unit", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "数量单位代码")
    private String qtyUnit;

    @TableField(value = "volume_unit", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "体积单位代码")
    private String volumeUnit;

    @TableField(value = "weight_unit", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "重量单位代码")
    private String weightUnit;

    @TableField(value = "pack_snapshot", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "包装层级及单位换算快照")
    private String packSnapshot;

    @TableField(value = "price", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "单价")
    private BigDecimal price;

    @TableField(value = "currency_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "币别代码")
    private String currencyCode;

    @TableField(value = "receive_time", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "首次入库时间，盘盈取确认时间")
    private LocalDateTime receiveTime;

    @TableField(value = "sku_cost_type", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "入库时商品计费分类")
    private String skuCostType;

    @TableField(value = "sku_ext_json", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "商品扩展快照")
    private String skuExtJson;

    @TableField(value = "item_ext_json", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "收货属性快照")
    private String itemExtJson;

    @TableField(value = "expiry_type", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "有效期起算依据快照")
    private ExpiryTypeEnum expiryType;

    @TableField(value = "expiry_days", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "有效期天数快照")
    private Integer expiryDays;

    @TableField(value = "converted_area", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "单位商品换算面积快照")
    private BigDecimal convertedArea;

    @TableField(value = "converted_volume", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "单位商品换算体积快照")
    private BigDecimal convertedVolume;

    @TableField(value = "converted_gross_weight", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "单位商品换算毛重快照")
    private BigDecimal convertedGrossWeight;

    @TableField(value = "converted_net_weight", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "单位商品换算净重快照")
    private BigDecimal convertedNetWeight;

    @TableField(value = "area_unit", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "面积单位代码")
    private String areaUnit;

    @TableField(value = "remark", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "备注")
    private String remark;

    @TableField(value = "create_id", fill = FieldFill.INSERT, updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "创建人主键")
    private String createId;

    @TableField(value = "create_time", fill = FieldFill.INSERT, updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
