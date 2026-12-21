package com.joeableframework.ecwms.modules.analysis.domain;

import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockReportQuery.Metric;
import lombok.Value;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Value
public class AnalysisScope {
    AnalysisView view;
    String timeZone;
    String systemZone;
    LocalDateTime cutoff;
    LocalDate today;
    LocalDate startDate;
    LocalDate endDate;
    LocalDate previousStart;
    Metric metric;
    List<Integer> limits;
    Boolean inbound;
    Boolean outbound;
}
