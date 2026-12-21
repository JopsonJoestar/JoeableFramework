package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Schema(description = "每日来源的原始计量和折算量")
public class RentSource {

    @Schema(description = "库存来源主键")
    private String stockOriginId;

    @Schema(description = "货主主键")
    private String shipperId;

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "计费分类")
    private String skuCostType;

    @Schema(description = "保税标记")
    private Boolean bonded;

    @Schema(description = "首次入库时间（仓库当地时间）")
    private LocalDateTime receiveTime;

    @Schema(description = "起租日")
    private LocalDate billableFrom;

    @Schema(description = "原计量单位")
    private String sourceUnit;

    @Schema(description = "期初原计量值")
    private BigDecimal originalOpening;

    @Schema(description = "期初换算值")
    private BigDecimal convertedOpening;

    @Schema(description = "期末原计量值")
    private BigDecimal originalClosing;

    @Schema(description = "期末换算值")
    private BigDecimal convertedClosing;

    @Schema(description = "期初实物托盘号")
    private List<String> openingPallets;

    @Schema(description = "期末实物托盘号")
    private List<String> closingPallets;
}
