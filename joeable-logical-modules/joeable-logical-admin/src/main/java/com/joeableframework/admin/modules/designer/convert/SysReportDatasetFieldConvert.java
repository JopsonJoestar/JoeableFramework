package com.joeableframework.admin.modules.designer.convert;

import com.joeableframework.admin.modules.designer.domain.entity.SysReportDatasetField;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysReportDatasetFieldConvert {
    SysReportDatasetField toEntity(ReportDefinition.Field source);
    ReportDefinition.Field toDefinition(SysReportDatasetField source);
}
