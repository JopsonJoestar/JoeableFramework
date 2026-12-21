package com.joeableframework.admin.modules.designer.domain.dto.record;

import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

public final class ReportRuntime {
    private ReportRuntime() {}

    public record Run(@NotBlank @Size(max = 50) String reportCode,
                      @NotNull Map<String, Object> parameters) {
    }
    public record Receipt(String runId, long expiresIn) {}
    public record Parameter(String paramCode, String paramName, String dataType, Object defaultValue,
                            boolean required, boolean queryVisible, String controlType, Map<String, Object> control) {}
    public record Definition(String reportCode, String reportName, long version, List<Parameter> parameterDefinitions) {}
    public record Result(ReportDefinition definition, ExpandedReport report,
                         Map<String, Map<String, Object>> parameters,
                         List<Parameter> parameterDefinitions, long expiresIn, List<String> allowedActions) {}
}
