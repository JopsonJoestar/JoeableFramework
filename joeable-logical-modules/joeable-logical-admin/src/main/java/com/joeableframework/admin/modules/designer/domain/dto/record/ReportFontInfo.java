package com.joeableframework.admin.modules.designer.domain.dto.record;

import java.util.List;

public record ReportFontInfo(String family, String label, String category, boolean available,
                             String error, String unicodeRange, List<Face> faces) {
    public record Face(int weight, boolean italic, String version) { }
}
