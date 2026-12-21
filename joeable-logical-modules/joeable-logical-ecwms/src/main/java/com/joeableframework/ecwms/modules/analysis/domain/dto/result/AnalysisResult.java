package com.joeableframework.ecwms.modules.analysis.domain.dto.result;

import lombok.Value;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Value
public class AnalysisResult {
    String warehouseId;
    String warehouseName;
    String timeZone;
    Long cutoff;
    LocalDate today;
    LocalDate startDate;
    LocalDate endDate;
    Boolean restricted;
    Map<String, Long> pending;
    List<AnalysisRow> items;
    Long total;
}
