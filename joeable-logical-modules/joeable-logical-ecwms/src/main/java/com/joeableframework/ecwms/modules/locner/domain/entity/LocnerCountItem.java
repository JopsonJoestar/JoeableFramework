package com.joeableframework.ecwms.modules.locner.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.LocnerCountStatusEnum;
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
@TableName(value = "w_locner_count_item")
@Schema(description = "库存盘点明细表")
public class LocnerCountItem extends CrudEntity {

    @TableId(value = "locner_count_item_id")
    @Schema(description = "库存盘点明细主键")
    private String locnerCountItemId;

    @TableField(value = "locner_count_id")
    @Schema(description = "库存盘点主键")
    private String locnerCountId;

    @TableField(value = "locner_count_status")
    @Schema(description = "库存盘点状态")
    private LocnerCountStatusEnum locnerCountStatus;

    @TableField(value = "stock_item_id")
    @Schema(description = "被盘库存主键，新增盘盈时留空")
    private String stockItemId;

    @TableField(value = "stock_version")
    @Schema(description = "盘点基准库存版本")
    private Long stockVersion;

    @TableField(value = "ware_bin_id")
    @Schema(description = "库位主键")
    private String wareBinId;

    @TableField(value = "ware_bin_code")
    @Schema(description = "库位代码")
    private String wareBinCode;

    @TableField(value = "pallet_no")
    @Schema(description = "托盘号")
    private String palletNo;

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

    @TableField(value = "pack_id")
    @Schema(description = "包装主键")
    private String packId;

    @TableField(value = "batch_no")
    @Schema(description = "批次号")
    private String batchNo;

    @TableField(value = "production_date")
    @Schema(description = "生产日期")
    private LocalDate productionDate;

    @TableField(value = "expiry_date")
    @Schema(description = "到期日期")
    private LocalDate expiryDate;

    @TableField(value = "country_code")
    @Schema(description = "国别代码")
    private String countryCode;

    @TableField(value = "bonded")
    @Schema(description = "是否保税")
    private Boolean bonded;

    @TableField(value = "qc_status")
    @Schema(description = "质检状态代码")
    private QcStatusEnum qcStatus;

    @TableField(value = "stock_piece")
    @Schema(description = "账面件数")
    private BigDecimal stockPiece;

    @TableField(value = "stock_qty")
    @Schema(description = "账面数量")
    private BigDecimal stockQty;

    @TableField(value = "stock_volume")
    @Schema(description = "账面体积")
    private BigDecimal stockVolume;

    @TableField(value = "stock_net_weight")
    @Schema(description = "账面净重")
    private BigDecimal stockNetWeight;

    @TableField(value = "stock_gross_weight")
    @Schema(description = "账面毛重")
    private BigDecimal stockGrossWeight;

    @TableField(value = "count_piece")
    @Schema(description = "实盘件数")
    private BigDecimal countPiece;

    @TableField(value = "count_qty")
    @Schema(description = "实盘数量")
    private BigDecimal countQty;

    @TableField(value = "count_volume")
    @Schema(description = "实盘体积")
    private BigDecimal countVolume;

    @TableField(value = "count_net_weight")
    @Schema(description = "实盘净重")
    private BigDecimal countNetWeight;

    @TableField(value = "count_gross_weight")
    @Schema(description = "实盘毛重")
    private BigDecimal countGrossWeight;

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

    @TableField(value = "frozen")
    @Schema(description = "是否已按本次盘点冻结")
    private Boolean frozen;

    @TableField(value = "locner_frozen_item_id")
    @Schema(description = "盘点专属冻结明细")
    private String locnerFrozenItemId;

    @TableField(value = "count_id")
    @Schema(description = "盘点人主键")
    private String countId;

    @TableField(value = "count_time")
    @Schema(description = "盘点时间")
    private LocalDateTime countTime;

    @TableField(value = "item_ext_json")
    @Schema(description = "明细扩展JSON")
    private String itemExtJson;

    @TableField(value = "count_group_id")
    @Schema(description = "同一实物盘点组")
    private String countGroupId;

    @TableField(value = "round_no")
    @Schema(description = "盘点轮次")
    private Integer roundNo;

    @TableField(value = "group_qty")
    @Schema(description = "本组实盘总量")
    private BigDecimal groupQty;

    @TableField(value = "loss_qty")
    @Schema(description = "来源分摊盘亏量")
    private BigDecimal lossQty;

    @TableField(value = "stock_area")
    @Schema(description = "账面面积")
    private BigDecimal stockArea;

    @TableField(value = "count_area")
    @Schema(description = "实盘面积")
    private BigDecimal countArea;

    @TableField(value = "area_unit")
    @Schema(description = "面积单位代码")
    private String areaUnit;

    @TableField(value = "recount_id")
    @Schema(description = "复盘关联单")
    private String recountId;

    @TableField(value = "request_key")
    @Schema(description = "登记执行键")
    private String requestKey;

    @TableField(value = "request_hash")
    @Schema(description = "登记请求摘要")
    private String requestHash;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
