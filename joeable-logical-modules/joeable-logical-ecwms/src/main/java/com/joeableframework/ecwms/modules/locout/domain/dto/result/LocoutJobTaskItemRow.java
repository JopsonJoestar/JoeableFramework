package com.joeableframework.ecwms.modules.locout.domain.dto.result;

import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuPackSnapshot;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

@Getter
@Setter
@Schema(description = "出库作业商品行")
public class LocoutJobTaskItemRow {

    @Schema(description = "出库作业任务明细主键")
    private String locoutJobTaskItemId;

    @Schema(description = "出库作业单主键")
    private String locoutJobId;

    @Schema(description = "出库订单明细主键")
    private String locoutOrderItemId;

    @Schema(description = "行号")
    private Integer lineNo;

    @Schema(description = "出库状态")
    private LocoutStatusEnum locoutStatus;

    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "货主主键")
    private String shipperId;

    @Schema(description = "供应商主键")
    private String supplierId;

    @Schema(description = "商品主键")
    private String skuId;

    @Schema(description = "商品代码快照")
    private String skuCode;

    @Schema(description = "客户商品代码快照")
    private String customerSkuCode;

    @Schema(description = "商品名称快照")
    private String skuName;

    @Schema(description = "商品规格快照")
    private String skuSpec;

    @Schema(description = "商品型号快照")
    private String skuModel;

    @Schema(description = "商品条码快照")
    private String barcode;

    @Schema(description = "HS编码快照")
    private String hsCode;

    @Schema(description = "商品备案号快照")
    private String customsRecordNo;

    @Schema(description = "批次号")
    private String batchNo;

    @Schema(description = "托盘号")
    private String palletNo;

    @Schema(description = "生产日期")
    private LocalDate productionDate;

    @Schema(description = "到期日期")
    private LocalDate expiryDate;

    @Schema(description = "实际原产国代码")
    private String countryCode;

    @Schema(description = "质检状态代码")
    private QcStatusEnum qcStatus;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "任务件数")
    private BigDecimal taskPiece;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "任务数量")
    private BigDecimal taskQty;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "任务体积")
    private BigDecimal taskVolume;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "任务净重")
    private BigDecimal taskNetWeight;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "任务毛重")
    private BigDecimal taskGrossWeight;

    @Schema(description = "包装主键")
    private String packId;

    @Schema(description = "件数单位代码")
    private String pieceUnit;

    @Schema(description = "数量单位代码")
    private String qtyUnit;

    @Schema(description = "体积单位代码")
    private String volumeUnit;

    @Schema(description = "重量单位代码")
    private String weightUnit;

    @Schema(description = "任务包装换算快照")
    private SkuPackSnapshot packSnapshot;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "单价")
    private BigDecimal price;

    @Schema(description = "币别代码")
    private String currencyCode;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "总金额")
    private BigDecimal totalAmount;

    @Schema(description = "明细扩展JSON")
    private Map<String, Object> itemExtJson;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "乐观锁版本号")
    private Long version;

    @Schema(description = "货主名称")
    private String shipperName;

    @Schema(description = "包装名称")
    private String packName;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已分配件数")
    private BigDecimal planPiece;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已分配数量")
    private BigDecimal planQty;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已分配体积")
    private BigDecimal planVolume;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已分配净重")
    private BigDecimal planNetWeight;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已分配毛重")
    private BigDecimal planGrossWeight;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已拣货件数")
    private BigDecimal pickPiece;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已拣货数量")
    private BigDecimal pickQty;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已拣货体积")
    private BigDecimal pickVolume;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已拣货净重")
    private BigDecimal pickNetWeight;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已拣货毛重")
    private BigDecimal pickGrossWeight;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已复核件数")
    private BigDecimal reviewPiece;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已复核数量")
    private BigDecimal reviewQty;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已复核体积")
    private BigDecimal reviewVolume;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已复核净重")
    private BigDecimal reviewNetWeight;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已复核毛重")
    private BigDecimal reviewGrossWeight;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已装车件数")
    private BigDecimal loadPiece;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已装车数量")
    private BigDecimal loadQty;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已装车体积")
    private BigDecimal loadVolume;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已装车净重")
    private BigDecimal loadNetWeight;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "已装车毛重")
    private BigDecimal loadGrossWeight;

    @Schema(description = "最近安排人员")
    private String planId;

    @Schema(description = "最近安排时间")
    private LocalDateTime planTime;

    @Schema(description = "作业号")
    private String locoutJobNo;

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "波次主键")
    private String locoutJobWaveId;
}
