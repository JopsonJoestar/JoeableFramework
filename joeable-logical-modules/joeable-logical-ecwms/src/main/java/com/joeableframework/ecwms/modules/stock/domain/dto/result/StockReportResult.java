package com.joeableframework.ecwms.modules.stock.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.time.LocalDate;
import java.util.List;

@Value
@Schema(description = "库存报表及同一次查询使用的业务期间")
public class StockReportResult {
    @Schema(description = "当前页或分单位合计")
    List<StockReportRow> items;
    @Schema(description = "总行数")
    Long total;
    @Schema(description = "过账截止毫秒")
    Long cutoff;
    @Schema(description = "仓库时区")
    String timeZone;
    @Schema(description = "期间开始日")
    LocalDate startDate;
    @Schema(description = "统计截止日")
    LocalDate endDate;
    @Schema(description = "仓库当前业务日")
    LocalDate today;
}
