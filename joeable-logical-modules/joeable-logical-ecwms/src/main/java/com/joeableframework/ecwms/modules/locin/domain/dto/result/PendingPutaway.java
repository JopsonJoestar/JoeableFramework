package com.joeableframework.ecwms.modules.locin.domain.dto.result;

import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "待上架库存")
public class PendingPutaway {

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "货主名称")
    private String shipperName;

    @Schema(description = "批号")
    private String batchNo;

    @Schema(description = "托盘号")
    private String palletNo;

    @Schema(description = "原始收货托盘号")
    private String originalPalletNo;

    @Schema(description = "品质")
    private QcStatusEnum qcStatus;

    @Schema(description = "主单位数量")
    private BigDecimal qty;

    @Schema(description = "折算件数")
    private BigDecimal piece;

    @Schema(description = "数量单位")
    private String qtyUnit;

    @Schema(description = "件数单位")
    private String pieceUnit;

    @Schema(description = "库位编码")
    private String wareBinCode;

    @Schema(description = "库存来源")
    private String stockOriginId;

    @Schema(description = "收货登记主键")
    private String locinJobActItemId;

    @Schema(description = "作业任务主键")
    private String locinJobTaskItemId;

    @Schema(description = "待上架库存主键")
    private String stockItemId;

    @Schema(description = "货主主键")
    private String shipperId;

    @Schema(description = "商品主键")
    private String skuId;

    @Schema(description = "收货时间")
    private LocalDateTime receiveTime;

    @Schema(description = "主单位精度")
    private Integer decimalPlaces;

    @Schema(description = "本行未执行计划量")
    private BigDecimal planQty;

    @Schema(description = "计划或推荐库位")
    private String planWareBinCode;
}
