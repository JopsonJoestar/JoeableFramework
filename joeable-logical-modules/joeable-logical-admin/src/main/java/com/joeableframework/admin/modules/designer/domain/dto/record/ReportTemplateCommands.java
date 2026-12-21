package com.joeableframework.admin.modules.designer.domain.dto.record;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;

public final class ReportTemplateCommands {
    private ReportTemplateCommands() {}

    public record Choice(String reportCode, String reportName) {}
    public record Inspect(@NotBlank(message = "请选择内置模板") @Size(max = 50, message = "模板代码最多50字符") String templateCode) {}
    public record Import(@NotBlank(message = "请选择内置模板") @Size(max = 50, message = "模板代码最多50字符") String templateCode, boolean updateExisting,
                         @Size(max = 32, message = "报表主键最多32字符") String existingReportId, @PositiveOrZero(message = "模板版本不能小于0") Long version) {}
    public record Existing(String sysReportId, String reportName, long version, boolean disabled) {}
    public record Inspection(String reportCode, String reportName, int sheetCount, int datasetCount,
                             int imageCount, List<String> missingDependencies, Existing existing) {}
}
