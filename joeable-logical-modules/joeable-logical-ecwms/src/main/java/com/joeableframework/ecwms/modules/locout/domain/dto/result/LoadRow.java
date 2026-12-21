package com.joeableframework.ecwms.modules.locout.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Schema(description = "装车业务资料")
public class LoadRow {

    @Schema(description = "车辆主键")
    private String vehicleId;

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "装车单主键")
    private String locoutLoadId;

    @Schema(description = "装车单号")
    private String locoutLoadNo;

    @Schema(description = "车牌")
    private String vehicleNo;

    @Schema(description = "装车时间")
    private LocalDateTime loadTime;

    @Schema(description = "装车方式")
    private String selectionMode;

    @Schema(description = "出库状态")
    private Integer locoutStatus;

    @Schema(description = "版本号")
    private Long version;

    @Schema(description = "司机姓名")
    private String driverName;

    @Schema(description = "数量合计")
    private BigDecimal totalQty;

    @Schema(description = "件数合计")
    private BigDecimal totalPiece;

    @Schema(description = "件数单位")
    private String pieceUnit;

    @Schema(description = "数量单位")
    private String qtyUnit;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "装车内容")
    private List<LoadItemRow> items;
}
