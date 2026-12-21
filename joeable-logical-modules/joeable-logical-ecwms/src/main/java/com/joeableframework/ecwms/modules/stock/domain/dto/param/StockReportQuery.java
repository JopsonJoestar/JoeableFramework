package com.joeableframework.ecwms.modules.stock.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@Schema(description = "库存综合查询，日期按仓库所在地解释")
public class StockReportQuery extends PageQuery {

    public enum Metric { QUANTITY, PIECE, NET, GROSS, VOLUME }
    public enum Adjustment { GAIN, LOSS }
    public enum ExpiryStatus { EXPIRED, TODAY, WARNING, NORMAL, UNKNOWN }

    @Schema(description = "仓库主键")
    @NotBlank
    @Size(max = 32)
    private String warehouseId;

    @Schema(description = "期间开始日期")
    private LocalDate startDate;

    @Schema(description = "统计日期或期间结束日期")
    private LocalDate endDate;

    @Schema(description = "首次查询返回的过账截止毫秒")
    @Positive
    private Long cutoff;

    @Schema(description = "委托人主键")
    @Size(max = 32)
    private String entrusterId;

    @Schema(description = "货主主键")
    @Size(max = 32)
    private String shipperId;

    @Schema(description = "商品主键")
    @Size(max = 32)
    private String skuId;

    @Schema(description = "库存来源主键")
    @Size(max = 32)
    private String stockOriginId;

    @Schema(description = "委托人编码或名称")
    @Size(max = 100)
    private String client;

    @Schema(description = "货主编码或名称")
    @Size(max = 100)
    private String owner;

    @Schema(description = "商品编码或名称")
    @Size(max = 100)
    private String sku;

    @Schema(description = "供应商编码或名称")
    @Size(max = 100)
    private String supplier;

    @Schema(description = "包装名称")
    @Size(max = 100)
    private String packName;

    @Schema(description = "批次号")
    @Size(max = 100)
    private String batchNo;

    @Schema(description = "按完整批次追溯（空值匹配无批次）")
    private Boolean exactBatch;

    @Schema(description = "实物托盘")
    @Size(max = 100)
    private String palletNo;

    @Schema(description = "库位")
    @Size(max = 100)
    private String wareBinCode;

    @Schema(description = "品质")
    private QcStatusEnum qcStatus;

    @Schema(description = "订单号")
    @Size(max = 100)
    private String orderNo;

    @Schema(description = "作业单号")
    @Size(max = 100)
    private String jobNo;

    @Schema(description = "波次号")
    @Size(max = 100)
    private String waveNo;

    @Schema(description = "装车单号")
    @Size(max = 100)
    private String loadNo;

    @Schema(description = "客户订单号")
    @Size(max = 100)
    private String customerOrderNo;

    @Schema(description = "平台")
    @Size(max = 100)
    private String platformCode;

    @Schema(description = "快递单号")
    @Size(max = 100)
    private String expressNo;

    @Schema(description = "车牌")
    @Size(max = 100)
    private String vehicleNo;

    @Schema(description = "承运商")
    @Size(max = 100)
    private String carrier;

    @Schema(description = "数量单位")
    @Size(max = 100)
    private String qtyUnit;

    @Schema(description = "件数单位")
    @Size(max = 100)
    private String pieceUnit;

    @Schema(description = "体积单位")
    @Size(max = 100)
    private String volumeUnit;

    @Schema(description = "重量单位")
    @Size(max = 100)
    private String weightUnit;

    @Schema(description = "统计指标")
    private Metric metric;

    @Schema(description = "盘盈亏追溯方向")
    private Adjustment adjustment;

    @Schema(description = "五个库龄分界值")
    @Size(min = 5, max = 5)
    private List<@NotNull @Positive Integer> limits;

    @Schema(description = "库龄分段序号")
    @Min(0)
    @Max(5)
    private Integer bucket;

    @Schema(description = "临时预警天数")
    @Min(0)
    private Integer warningDays;

    @Schema(description = "按汇总行推算出的到期日追溯")
    private LocalDate exactExpiry;

    @Schema(description = "按汇总行生产日期追溯，包括未知生产日期")
    private Boolean matchProduction;

    @Schema(description = "汇总行生产日期")
    private LocalDate exactProduction;

    @Schema(description = "效期状态")
    private ExpiryStatus expiryStatus;
}
