package com.joeableframework.ecwms.modules.stock.domain;

import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockReportQuery;
import lombok.Value;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 由服务端生成。流水时间使用系统时区，实际装车时间使用仓库时区。 */
@Value
public class StockReportScope {
    StockReport report;
    StockReport.View view;
    String timeZone;
    String systemZone;
    LocalDateTime cutoff;
    LocalDate today;
    LocalDate startDate;
    LocalDate endDate;
    LocalDateTime startTime;
    LocalDateTime endTime;
    LocalDateTime loadStart;
    LocalDateTime loadEnd;
    List<Integer> limits;
    StockReportQuery.Metric metric;
    Boolean current;
}
