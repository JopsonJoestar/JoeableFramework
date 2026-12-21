package com.joeableframework.ecwms.modules.stock.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.StockChangeEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "库存筛选")
public class StockPageQuery extends PageQuery {

    @Schema(description = "仓库主键")
    @Size(max = 32)
    private String warehouseId;

    @Schema(description = "委托人主键")
    @Size(max = 32)
    private String entrusterId;

    @Schema(description = "货主主键")
    @Size(max = 32)
    private String shipperId;

    @Schema(description = "商品主键")
    @Size(max = 32)
    private String skuId;

    @Schema(description = "商品编码或名称")
    @Size(max = 100)
    private String sku;

    @Schema(description = "货主编码或名称")
    @Size(max = 100)
    private String owner;

    @Schema(description = "委托人编码或名称")
    @Size(max = 100)
    private String client;

    @Schema(description = "批次号")
    @Size(max = 50)
    private String batchNo;

    @Schema(description = "托盘号")
    @Size(max = 50)
    private String palletNo;

    @Schema(description = "库位编码")
    @Size(max = 50)
    private String wareBinCode;

    @Schema(description = "库存来源主键")
    @Size(max = 32)
    private String stockOriginId;

    @Schema(description = "库存明细主键")
    @Size(max = 32)
    private String stockItemId;

    @Schema(description = "入库作业号")
    @Size(max = 80)
    private String locinJobNo;

    @Schema(description = "入库订单号")
    @Size(max = 80)
    private String locinOrderNo;

    @Schema(description = "品质")
    private QcStatusEnum qcStatus;

    @Schema(description = "存放阶段")
    private StockStageEnum stockStage;

    @Schema(description = "库存变动类型")
    private StockChangeEnum changeType;

    @Schema(description = "库位主键")
    @Size(max = 32)
    private String wareBinId;

    @Schema(description = "商品、托盘或库位条码")
    @Size(max = 100)
    private String keyword;

    @Schema(description = "精确匹配")
    private Boolean exact;

    @Schema(description = "仅有托盘的库存")
    private Boolean palletOnly;

    @Schema(description = "流水业务单号")
    @Size(max = 100)
    private String bizNo;

    @Schema(description = "盘盈单号")
    @Size(max = 100)
    private String locnerCountNo;
}
