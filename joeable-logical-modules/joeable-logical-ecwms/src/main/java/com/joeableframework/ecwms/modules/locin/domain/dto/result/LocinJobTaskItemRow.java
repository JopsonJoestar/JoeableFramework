package com.joeableframework.ecwms.modules.locin.domain.dto.result;

import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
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
@Schema(description = "入库作业商品行")
public class LocinJobTaskItemRow {

    @Schema(description = "入库作业任务明细主键")
    private String locinJobTaskItemId;

    @Schema(description = "入库作业单主键")
    private String locinJobId;

    @Schema(description = "入库订单明细主键")
    private String locinOrderItemId;

    @Schema(description = "行号")
    private Integer lineNo;

    @Schema(description = "入库状态")
    private LocinStatusEnum locinStatus;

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

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "累计登记件数")
    private BigDecimal actPiece;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "累计登记数量")
    private BigDecimal actQty;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "累计登记体积")
    private BigDecimal actVolume;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "累计登记净重")
    private BigDecimal actNetWeight;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "累计登记毛重")
    private BigDecimal actGrossWeight;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "累计上架件数")
    private BigDecimal putPiece;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "累计上架数量")
    private BigDecimal putQty;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "累计上架体积")
    private BigDecimal putVolume;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "累计上架净重")
    private BigDecimal putNetWeight;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "累计上架毛重")
    private BigDecimal putGrossWeight;

    @Schema(description = "计划库位主键")
    private String planWareBinId;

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

    @Schema(description = "是否强制完成")
    private Boolean forced;

    @Schema(description = "强制完成人")
    private String forceId;

    @Schema(description = "强制完成时间")
    private LocalDateTime forceTime;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "短收数量")
    private BigDecimal shortQty;

    @Schema(description = "货主名称")
    private String shipperName;

    @Schema(description = "包装名称")
    private String packName;
}
