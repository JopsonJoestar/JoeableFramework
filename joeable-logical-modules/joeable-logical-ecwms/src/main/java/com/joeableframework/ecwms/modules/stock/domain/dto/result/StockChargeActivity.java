package com.joeableframework.ecwms.modules.stock.domain.dto.result;

import com.joeableframework.ecwms.common.enums.CostJobTypeEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.common.enums.HandlingModeEnum;
import com.joeableframework.ecwms.common.enums.JobModeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 有效执行明细的只读投影。装车用仓库当地时间，其他节点为系统过账时间。 */
@Getter
@Setter
@Schema(description = "作业计费使用的实际执行记录")
public class StockChargeActivity {

    @Schema(description = "执行节点")
    private CostNodeEnum node;

    @Schema(description = "作业类型")
    private CostJobTypeEnum jobType;

    @Schema(description = "作业单主键")
    private String jobId;

    @Schema(description = "作业单号")
    private String jobNo;

    @Schema(description = "库存事件主键或复核执行键")
    private String eventId;

    @Schema(description = "库存流水明细或复核明细主键")
    private String eventItemId;

    @Schema(description = "业务执行明细主键")
    private String bizItemId;

    @Schema(description = "装车明细主键")
    private String loadItemId;

    @Schema(description = "装车单号")
    private String loadNo;

    @Schema(description = "承运商主键")
    private String carrierId;

    @Schema(description = "装卸队主键")
    private String loadingTeamId;

    @Schema(description = "叉车组主键")
    private String forkliftTeamId;

    @Schema(description = "吊机服务商主键")
    private String craneProviderId;

    @Schema(description = "理货公司主键")
    private String tallyCompanyId;

    @Schema(description = "实物集装箱号")
    private String containerNo;

    @Schema(description = "库存来源主键")
    private String stockOriginId;

    @Schema(description = "货主主键")
    private String shipperId;

    @Schema(description = "商品计费分类")
    private String skuCostType;

    @Schema(description = "商品主键")
    private String skuId;

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "实际批次号")
    private String batchNo;

    @Schema(description = "实物托盘号")
    private String palletNo;

    @Schema(description = "包装主键")
    private String packId;

    @Schema(description = "业务发生时的包装换算快照")
    private String packSnapshot;

    @Schema(description = "主数量单位代码")
    private String qtyUnit;

    @Schema(description = "件数单位代码")
    private String pieceUnit;

    @Schema(description = "体积单位代码")
    private String volumeUnit;

    @Schema(description = "重量单位代码")
    private String weightUnit;

    @Schema(description = "所属入库、移仓或出库作业的进度编码")
    private Integer jobStatus;

    @Schema(description = "作业方式")
    private JobModeEnum jobMode;

    @Schema(description = "装卸方式")
    private HandlingModeEnum handlingMode;

    @Schema(description = "实际执行时间，装车为仓库当地时间，其余为系统时间")
    private LocalDateTime businessTime;

    @Schema(description = "保税标记")
    private Boolean bonded;

    @Schema(description = "执行件数")
    private BigDecimal piece;

    @Schema(description = "执行主数量")
    private BigDecimal qty;

    @Schema(description = "净重")
    private BigDecimal netWeight;

    @Schema(description = "毛重")
    private BigDecimal grossWeight;

    @Schema(description = "体积")
    private BigDecimal volume;
}
