package com.joeableframework.admin.modules.designer.domain.dto.record;

import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import java.util.List;
import java.util.Map;

public record ExpandedReport(String runId, String sysReportId, long version, String reportName,
                             List<ReportDefinition.Sheet> sheets, Map<String, ReportPagination> pagination) {}
