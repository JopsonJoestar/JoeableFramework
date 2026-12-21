package com.joeableframework.admin.modules.designer.domain.dto.record;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;

public final class ReportCommands {
    private ReportCommands() {}
    public record Copy(@NotBlank String sysReportId, long version, @NotBlank @Size(max = 50) String reportCode,
                       @NotBlank @Size(max = 100) String reportName) {}
    public record Delete(@NotBlank String sysReportId, long version) {}
    public record State(@NotBlank String sysReportId, long version, @jakarta.validation.constraints.NotNull Boolean enabled) {}
    public record Interaction(@NotBlank String runId, @NotBlank String linkId, String elementId) {}
    public record Expression(@NotBlank @Size(max = 2000) String expression) {}
    @Schema(description = "报表格式示例，不读取或保存业务数据")
    public record FormatPreview(
            @Schema(description = "格式代码，空值表示常规") @Size(max = 100) String format,
            @Schema(description = "示例原值，数值使用普通十进制字符串") @NotNull @Size(max = 1000) String sampleValue,
            @Schema(description = "示例类型：NUMBER 数值、TEXT 文本或日期") @NotBlank @Pattern(regexp = "NUMBER|TEXT") String sampleType) {}
    public record Target(String type, String url, String sysReportId, String sheetId,
                         Map<String, Object> parameters) {}
}
