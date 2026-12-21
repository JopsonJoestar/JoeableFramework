package com.joeableframework.ecwms.modules.pda.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "手持拣货、复核及装车可执行的来源行")
public class PdaOutboundLine {

    @Schema(description = "拣货或复核明细主键")
    private String id;

    @Schema(description = "明细版本")
    private Long version;

    @Schema(description = "本次扫描范围内的合拣分组序号")
    private Integer groupNo;

    @Schema(description = "出库作业号")
    private String jobNo;

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "货主")
    private String shipperName;

    @Schema(description = "批号")
    private String batchNo;

    @Schema(description = "生产日期")
    private LocalDate productionDate;

    @Schema(description = "到期日期")
    private LocalDate expiryDate;

    @Schema(description = "库位编码")
    private String binCode;

    @Schema(description = "库位条码")
    private String binBarcode;

    @Schema(description = "实物托盘")
    private String palletNo;

    @Schema(description = "主数量单位")
    private String qtyUnit;

    @Schema(description = "件数单位")
    private String pieceUnit;

    @Schema(description = "本行应执行主数量")
    private BigDecimal qty;

    @Schema(description = "本行应执行件数")
    private BigDecimal piece;

    @Schema(description = "已执行主数量")
    private BigDecimal doneQty;

    @Schema(description = "已执行件数")
    private BigDecimal donePiece;

    @Schema(description = "未解决现场异常")
    private String exceptionReason;

    @Schema(description = "当前商品包装有效扫码倍率")
    private List<PdaPack> packs;
}
