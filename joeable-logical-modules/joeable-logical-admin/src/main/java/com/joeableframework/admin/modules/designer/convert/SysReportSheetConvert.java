package com.joeableframework.admin.modules.designer.convert;

import com.joeableframework.admin.modules.designer.domain.entity.SysReportSheet;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysReportSheetConvert {
    SysReportSheet toEntity(ReportDefinition.Sheet source);
    ReportDefinition.Sheet toDefinition(SysReportSheet source);
}
