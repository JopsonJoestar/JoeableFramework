package com.joeableframework.admin.modules.designer.domain.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;
import java.util.LinkedHashMap;
import java.util.Map;

@Data
public class ReportRunParam {
    @NotBlank
    private String sysReportId;
    @Min(0)
    private long version;
    private Map<String, Map<String, Object>> parameters = new LinkedHashMap<>();
}
