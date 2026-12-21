package com.joeableframework.admin.modules.designer.dto.record;

import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import java.util.List;

public record Provider(String code, String label, List<ReportDefinition.Field> fields, List<ReportDefinition.Param> parameters) {}
