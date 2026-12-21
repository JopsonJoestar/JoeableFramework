package com.joeableframework.admin.modules.designer.domain.dto.record;

import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import java.util.List;
import java.util.Map;

/** 仅用于页面排版，不包含正式运行标识或输出授权。 */
public record ReportDraftPreviewResult(String reportName, List<ReportDefinition.Sheet> sheets,
                                       Map<String, ReportPagination> pagination) {}
