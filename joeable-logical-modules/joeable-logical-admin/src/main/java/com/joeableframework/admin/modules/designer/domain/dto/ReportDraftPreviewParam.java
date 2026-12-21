package com.joeableframework.admin.modules.designer.domain.dto;

import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record ReportDraftPreviewParam(@NotNull ReportDefinition definition,
                                      @NotNull Map<String, Map<String, Object>> parameters) {}
