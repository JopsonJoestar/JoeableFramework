package com.joeableframework.ecwms.modules.stock.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.StockChangeEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "只读库存与追溯行")
public class StockRow extends AuditResult {

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "仓库")
    private String warehouseName;

    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "委托人")
    private String entrusterName;

    @Schema(description = "货主主键")
    private String shipperId;

    @Schema(description = "货主")
    private String shipperName;

    @Schema(description = "商品主键")
    private String skuId;

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "品质")
    private QcStatusEnum qcStatus;

    @Schema(description = "数量单位")
    private String qtyUnit;

    @Schema(description = "件数单位")
    private String pieceUnit;

    @Schema(description = "数量单位名称")
    private String qtyUnitName;

    @Schema(description = "件数单位名称")
    private String pieceUnitName;

    @Schema(description = "在库数量")
    private BigDecimal stockQty;

    @Schema(description = "在库件数")
    private BigDecimal stockPiece;

    @Schema(description = "可用数量")
    private BigDecimal availableQty;

    @Schema(description = "待上架数量")
    private BigDecimal receivingQty;

    @Schema(description = "残次品数量")
    private BigDecimal defectiveQty;

    @Schema(description = "已占用")
    private BigDecimal usedQty;

    @Schema(description = "冻结")
    private BigDecimal frozenQty;

    @Schema(description = "库存明细主键")
    private String stockItemId;

    @Schema(description = "库存来源主键")
    private String stockOriginId;

    @Schema(description = "库存阶段")
    private StockStageEnum stockStage;

    @Schema(description = "实物托盘")
    private String palletNo;

    @Schema(description = "原始收货托盘")
    private String originalPalletNo;

    @Schema(description = "库区")
    private String wareZoneName;

    @Schema(description = "库位编码")
    private String wareBinCode;

    @Schema(description = "批号")
    private String batchNo;

    @Schema(description = "生产日期")
    private LocalDate productionDate;

    @Schema(description = "到期日期")
    private LocalDate expiryDate;

    @Schema(description = "包装快照名称")
    private String packName;

    @Schema(description = "原产国")
    private String countryCode;

    @Schema(description = "占用面积")
    private BigDecimal stockArea;

    @Schema(description = "体积")
    private BigDecimal stockVolume;

    @Schema(description = "毛重")
    private BigDecimal stockGrossWeight;

    @Schema(description = "净重")
    private BigDecimal stockNetWeight;

    @Schema(description = "体积单位")
    private String volumeUnit;

    @Schema(description = "重量单位")
    private String weightUnit;

    @Schema(description = "面积单位")
    private String areaUnit;

    @Schema(description = "订单主键")
    private String locinOrderId;

    @Schema(description = "入库订单号")
    private String locinOrderNo;

    @Schema(description = "作业主键")
    private String locinJobId;

    @Schema(description = "入库作业号")
    private String locinJobNo;

    @Schema(description = "登记主键")
    private String locinJobActItemId;

    @Schema(description = "原始收货时间")
    private LocalDateTime receiveTime;

    @Schema(description = "原始实收量")
    private BigDecimal actQty;

    @Schema(description = "原始件数")
    private BigDecimal actPiece;

    @Schema(description = "收货已撤销")
    private Boolean cancelled;

    @Schema(description = "是否保税")
    private Boolean bonded;

    @Schema(description = "仓库备案号")
    private String recordCode;

    @Schema(description = "海关账册")
    private String customsEmsNo;

    @Schema(description = "商品备案号")
    private String customsRecordNo;

    @Schema(description = "HS编码")
    private String hsCode;

    @Schema(description = "库存事件主键")
    private String stockEventId;

    @Schema(description = "流水主键")
    private String stockEventItemId;

    @Schema(description = "操作时间")
    private LocalDateTime eventTime;

    @Schema(description = "业务单号")
    private String bizNo;

    @Schema(description = "被冲销事件")
    private String reversedEventId;

    @Schema(description = "变动类型")
    private StockChangeEnum changeType;

    @Schema(description = "变动前")
    private BigDecimal beforeQty;

    @Schema(description = "变动数量")
    private BigDecimal deltaQty;

    @Schema(description = "变动件数")
    private BigDecimal deltaPiece;

    @Schema(description = "毛重变动")
    private BigDecimal deltaGrossWeight;

    @Schema(description = "净重变动")
    private BigDecimal deltaNetWeight;

    @Schema(description = "面积变动")
    private BigDecimal deltaArea;

    @Schema(description = "体积变动")
    private BigDecimal deltaVolume;

    @Schema(description = "变动后")
    private BigDecimal afterQty;

    @Schema(description = "余额版本")
    private Long version;

    @Schema(description = "库位主键")
    private String wareBinId;

    @Schema(description = "库位条码")
    private String wareBinBarcode;

    @Schema(description = "扫码内容匹配商品")
    private Boolean skuMatched;

    @Schema(description = "包装主键")
    private String packId;

    @Schema(description = "移仓占用")
    private BigDecimal moveUsedQty;

    @Schema(description = "可操作数量")
    private BigDecimal freeQty;

    @Schema(description = "出库占用")
    private BigDecimal locoutUsedQty;

    @Schema(description = "盘盈单主键")
    private String locnerCountId;

    @Schema(description = "盘盈单号")
    private String locnerCountNo;

    @Schema(description = "占用变化")
    private BigDecimal deltaUsedQty;

    @Schema(description = "冻结变化")
    private BigDecimal deltaFrozenQty;

    @Schema(description = "原占用量")
    private BigDecimal beforeUsedQty;

    @Schema(description = "变动后占用量")
    private BigDecimal afterUsedQty;

    @Schema(description = "原冻结量")
    private BigDecimal beforeFrozenQty;

    @Schema(description = "变动后冻结量")
    private BigDecimal afterFrozenQty;
}
