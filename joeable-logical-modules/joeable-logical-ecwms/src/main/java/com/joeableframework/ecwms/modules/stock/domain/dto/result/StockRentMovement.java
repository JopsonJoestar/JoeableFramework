package com.joeableframework.ecwms.modules.stock.domain.dto.result;

import com.joeableframework.ecwms.common.enums.StockChangeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "仓租重放所需的库存事件、来源和实装时间")
public class StockRentMovement {

    @Schema(description = "库存事件主键")
    private String stockEventId;

    @Schema(description = "流水行主键")
    private String stockEventItemId;

    @Schema(description = "原始单号")
    private String bizNo;

    @Schema(description = "系统过账时间")
    private LocalDateTime eventTime;

    @Schema(description = "仓库当地实际装车时间")
    private LocalDateTime loadTime;

    @Schema(description = "库存变动类型")
    private StockChangeEnum changeType;

    @Schema(description = "库存来源主键")
    private String stockOriginId;

    @Schema(description = "来源首次收货或盘盈时间")
    private LocalDateTime receiveTime;

    @Schema(description = "货主主键")
    private String shipperId;

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "商品计费分类")
    private String skuCostType;

    @Schema(description = "保税标记")
    private Boolean bonded;

    @Schema(description = "来源包装快照")
    private String packSnapshot;

    @Schema(description = "变动实物托盘号")
    private String palletNo;

    @Schema(description = "主数量变化")
    private BigDecimal deltaQty;

    @Schema(description = "数量单位")
    private String qtyUnit;

    @Schema(description = "件数变化")
    private BigDecimal deltaPiece;

    @Schema(description = "件数单位")
    private String pieceUnit;

    @Schema(description = "体积变化")
    private BigDecimal deltaVolume;

    @Schema(description = "体积单位")
    private String volumeUnit;

    @Schema(description = "净重变化")
    private BigDecimal deltaNetWeight;

    @Schema(description = "毛重变化")
    private BigDecimal deltaGrossWeight;

    @Schema(description = "重量单位")
    private String weightUnit;
}
