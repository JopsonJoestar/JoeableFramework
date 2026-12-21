package com.joeableframework.admin.modules.designer.dto.record;

import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import java.util.Map;

public record Contents(ReportDefinition definition, Map<String,byte[]> assets, Map<String,String> drillTargets, Map<String,String> drillSheets) {}
