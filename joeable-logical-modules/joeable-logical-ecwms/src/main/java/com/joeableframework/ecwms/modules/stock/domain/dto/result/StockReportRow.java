package com.joeableframework.ecwms.modules.stock.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockReportQuery.ExpiryStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "综合查询行，数量与单位配套返回")
public class StockReportRow extends AuditResult {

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

    @Schema(description = "供应商")
    private String supplierName;

    @Schema(description = "商品主键")
    private String skuId;

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "数量单位")
    private String qtyUnit;

    @Schema(description = "件数单位")
    private String pieceUnit;

    @Schema(description = "体积单位")
    private String volumeUnit;

    @Schema(description = "重量单位")
    private String weightUnit;

    @Schema(description = "数量单位名称")
    private String qtyUnitName;

    @Schema(description = "件数单位名称")
    private String pieceUnitName;

    @Schema(description = "重量单位名称")
    private String weightUnitName;

    @Schema(description = "体积单位名称")
    private String volumeUnitName;

    @Schema(description = "主数量")
    private BigDecimal stockQty;

    @Schema(description = "件数")
    private BigDecimal stockPiece;

    @Schema(description = "净重")
    private BigDecimal stockNetWeight;

    @Schema(description = "毛重")
    private BigDecimal stockGrossWeight;

    @Schema(description = "体积")
    private BigDecimal stockVolume;

    @Schema(description = "正品数量")
    private BigDecimal normalQty;

    @Schema(description = "残次品数量")
    private BigDecimal defectiveQty;

    @Schema(description = "期初")
    private BigDecimal opening;

    @Schema(description = "入库")
    private BigDecimal inbound;

    @Schema(description = "出库")
    private BigDecimal outbound;

    @Schema(description = "盘盈")
    private BigDecimal gain;

    @Schema(description = "盘亏")
    private BigDecimal loss;

    @Schema(description = "期末")
    private BigDecimal closing;

    @Schema(description = "库存明细主键")
    private String stockItemId;

    @Schema(description = "来源主键")
    private String stockOriginId;

    @Schema(description = "库存事件主键")
    private String stockEventId;

    @Schema(description = "库存流水行主键")
    private String stockEventItemId;

    @Schema(description = "业务单号")
    private String bizNo;

    @Schema(description = "入库作业主键")
    private String locinJobId;

    @Schema(description = "入库作业单号")
    private String locinJobNo;

    @Schema(description = "入库订单主键")
    private String locinOrderId;

    @Schema(description = "入库订单号")
    private String locinOrderNo;

    @Schema(description = "盘点单号")
    private String locnerCountNo;

    @Schema(description = "出库作业主键")
    private String locoutJobId;

    @Schema(description = "出库作业单号")
    private String locoutJobNo;

    @Schema(description = "出库订单主键")
    private String locoutOrderId;

    @Schema(description = "出库订单号")
    private String locoutOrderNo;

    @Schema(description = "拣货明细主键")
    private String locoutJobPickItemId;

    @Schema(description = "复核明细主键")
    private String locoutJobReviewItemId;

    @Schema(description = "波次号")
    private String locoutJobWaveNo;

    @Schema(description = "装车单号")
    private String locoutLoadNo;

    @Schema(description = "客户订单号")
    private String customerOrderNo;

    @Schema(description = "平台")
    private String platformCode;

    @Schema(description = "承运商")
    private String carrierName;

    @Schema(description = "车牌")
    private String vehicleNo;

    @Schema(description = "快递单号")
    private String expressNo;

    @Schema(description = "仓库当地业务时间")
    private LocalDateTime businessTime;

    @Schema(description = "品质")
    private QcStatusEnum qcStatus;

    @Schema(description = "存放阶段")
    private StockStageEnum stockStage;

    @Schema(description = "库区")
    private String wareZoneName;

    @Schema(description = "库位")
    private String wareBinCode;

    @Schema(description = "实物托盘")
    private String palletNo;

    @Schema(description = "包装")
    private String packName;

    @Schema(description = "批次")
    private String batchNo;

    @Schema(description = "生产日期")
    private LocalDate productionDate;

    @Schema(description = "仓库当地首次入库时间")
    private LocalDateTime receiveTime;

    @Schema(description = "到期日期")
    private LocalDate expiryDate;

    @Schema(description = "效期状态")
    private ExpiryStatus expiryStatus;

    @Schema(description = "生效预警天数")
    private Integer warningDays;

    @Schema(description = "剩余天数")
    private Integer remainingDays;

    @Schema(description = "库龄")
    private Integer ageDays;

    @Schema(description = "第1段库存量")
    private BigDecimal bucket0;

    @Schema(description = "第2段库存量")
    private BigDecimal bucket1;

    @Schema(description = "第3段库存量")
    private BigDecimal bucket2;

    @Schema(description = "第4段库存量")
    private BigDecimal bucket3;

    @Schema(description = "第5段库存量")
    private BigDecimal bucket4;

    @Schema(description = "第6段库存量")
    private BigDecimal bucket5;

    @Schema(description = "缺少计量资料")
    private Boolean missingMeasure;

    @Schema(description = "库存位置或时间异常")
    private Boolean inconsistent;
}
