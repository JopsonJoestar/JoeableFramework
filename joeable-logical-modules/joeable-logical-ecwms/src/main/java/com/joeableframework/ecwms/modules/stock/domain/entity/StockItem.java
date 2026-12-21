package com.joeableframework.ecwms.modules.stock.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_stock_item")
@Schema(description = "库存明细表")
public class StockItem extends CrudEntity {

    @TableId(value = "stock_item_id")
    @Schema(description = "库存明细主键")
    private String stockItemId;

    @TableField(value = "stock_origin_id")
    @Schema(description = "库存来源主键")
    private String stockOriginId;

    @TableField(value = "warehouse_id")
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "ware_zone_id")
    @Schema(description = "库区主键")
    private String wareZoneId;

    @TableField(value = "ware_bin_id")
    @Schema(description = "库位主键")
    private String wareBinId;

    @TableField(value = "pallet_no")
    @Schema(description = "托盘号")
    private String palletNo;

    @TableField(value = "entruster_id")
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "shipper_id")
    @Schema(description = "货主主键")
    private String shipperId;

    @TableField(value = "sku_id")
    @Schema(description = "商品主键")
    private String skuId;

    @TableField(value = "stock_stage")
    @Schema(description = "库存存放状态")
    private StockStageEnum stockStage;

    @TableField(value = "qc_status")
    @Schema(description = "质检状态代码")
    private QcStatusEnum qcStatus;

    @TableField(value = "stock_piece")
    @Schema(description = "在库件数")
    private BigDecimal stockPiece;

    @TableField(value = "stock_qty")
    @Schema(description = "在库数量")
    private BigDecimal stockQty;

    @TableField(value = "stock_volume")
    @Schema(description = "在库体积")
    private BigDecimal stockVolume;

    @TableField(value = "stock_net_weight")
    @Schema(description = "在库净重")
    private BigDecimal stockNetWeight;

    @TableField(value = "stock_gross_weight")
    @Schema(description = "在库毛重")
    private BigDecimal stockGrossWeight;

    @TableField(value = "used_qty")
    @Schema(description = "当前占用数量")
    private BigDecimal usedQty;

    @TableField(value = "frozen_qty")
    @Schema(description = "冻结数量")
    private BigDecimal frozenQty;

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

    @TableField(value = "put_time")
    @Schema(description = "最近一次实际上架时间")
    private LocalDateTime putTime;

    @TableField(value = "stock_area")
    @Schema(description = "在库占用面积")
    private BigDecimal stockArea;

    @TableField(value = "area_unit")
    @Schema(description = "面积单位代码")
    private String areaUnit;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
