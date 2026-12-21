package com.joeableframework.admin.modules.designer.dto.record;

import com.joeableframework.admin.modules.designer.domain.dto.record.ExpandedReport;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

public record Snapshot(int formatVersion, String userId, String sysRightsId, String sysOrgId,
                       ReportDefinition definition, ExpandedReport report, Map<String, Map<String, Object>> parameters,
                       @JsonInclude(JsonInclude.Include.NON_NULL) List<String> allowedActions) {
    public Snapshot(int formatVersion, String userId, String sysRightsId, String sysOrgId,
                    ReportDefinition definition, ExpandedReport report, Map<String, Map<String, Object>> parameters) {
        this(formatVersion, userId, sysRightsId, sysOrgId, definition, report, parameters, null);
    }

    public Snapshot restrictTo(List<String> current) {
        return new Snapshot(formatVersion, userId, sysRightsId, sysOrgId, definition, report, parameters,
                allowedActions.stream().filter(current::contains).toList());
    }
}
