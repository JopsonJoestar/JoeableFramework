package com.joeableframework.admin.modules.designer.dto.record;

import java.util.List;

public record Inspection(String reportName, String reportCode, int sheetCount, int datasetCount, int imageCount,
                         List<String> missingDependencies) {}
