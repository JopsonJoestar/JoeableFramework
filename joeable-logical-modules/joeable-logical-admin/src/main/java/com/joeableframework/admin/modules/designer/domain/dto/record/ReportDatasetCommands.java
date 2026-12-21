package com.joeableframework.admin.modules.designer.domain.dto.record;

import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

public final class ReportDatasetCommands {
    private ReportDatasetCommands() {}
    public record Describe(@NotNull ReportDefinition.Dataset dataset, boolean validate) {}
    public record Preview(@NotNull ReportDefinition.Dataset dataset, @NotNull Map<String, Object> parameters) {}
    public record Description(List<ReportDefinition.Field> fields, List<ReportDefinition.Param> parameters,
                              List<String> conflictingPaths, Integer rowCount) {
        public Description(List<ReportDefinition.Field> fields, List<ReportDefinition.Param> parameters, List<String> conflictingPaths) {
            this(fields, parameters, conflictingPaths, null);
        }
    }
    public record Result(List<ReportDefinition.Field> fields, List<Map<String, Object>> rows, long elapsedMs, boolean hasMore) {}
    public record AuthReference(String authRef, String description) {}
}
