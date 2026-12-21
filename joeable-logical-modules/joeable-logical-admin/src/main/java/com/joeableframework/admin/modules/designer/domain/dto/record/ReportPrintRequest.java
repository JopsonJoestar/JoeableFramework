package com.joeableframework.admin.modules.designer.domain.dto.record;

import com.joeableframework.admin.modules.designer.domain.model.PageLayout;
import java.util.List;

public record ReportPrintRequest(PageLayout layout, String requestId, String clientId,
                                 List<Binding> bindings, String reprintOf) {
    public record Binding(String sheetId, String profileId, String profileHash, int copies) { }
}
