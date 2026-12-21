package com.joeableframework.admin.modules.designer.convert;

import com.joeableframework.admin.modules.designer.domain.entity.SysReportDataset;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysReportDatasetConvert {
    SysReportDataset toEntity(ReportDefinition.Dataset source);
    ReportDefinition.Dataset toDefinition(SysReportDataset source);
}
