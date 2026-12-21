package com.joeableframework.admin.modules.designer.convert;

import com.joeableframework.admin.modules.designer.domain.entity.SysReportDatasetParam;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysReportDatasetParamConvert {
    @Mapping(target = "defaultValue", ignore = true)
    SysReportDatasetParam toEntity(ReportDefinition.Param source);
    @Mapping(target = "defaultValue", ignore = true)
    ReportDefinition.Param toDefinition(SysReportDatasetParam source);
}
