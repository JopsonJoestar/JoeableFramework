package com.joeableframework.ecwms.modules.locin.domain.dto.result;

import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "原始收货事件的分品质记录")
public class ReceiptRecord {

    @Schema(description = "作业任务主键")
    private String locinJobTaskItemId;

    @Schema(description = "商品主键")
    private String skuId;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "货主主键")
    private String shipperId;

    @Schema(description = "货主")
    private String shipperName;

    @Schema(description = "批号")
    private String batchNo;

    @Schema(description = "托盘号")
    private String palletNo;

    @Schema(description = "主单位代码")
    private String qtyUnit;

    @Schema(description = "件数单位代码")
    private String pieceUnit;

    @Schema(description = "收货登记主键")
    private String locinJobActItemId;

    @Schema(description = "收货事件主键")
    private String stockEventId;

    @Schema(description = "库存来源主键")
    private String stockOriginId;

    @Schema(description = "品质")
    private QcStatusEnum qcStatus;

    @Schema(description = "数量")
    private BigDecimal qty;

    @Schema(description = "件数")
    private BigDecimal piece;

    @Schema(description = "体积")
    private BigDecimal volume;

    @Schema(description = "毛重")
    private BigDecimal grossWeight;

    @Schema(description = "净重")
    private BigDecimal netWeight;

    @Schema(description = "收货位")
    private String wareBinCode;

    @Schema(description = "收货时间")
    private LocalDateTime receiveTime;

    @Schema(description = "是否已冲销")
    private Boolean cancelled;
}
