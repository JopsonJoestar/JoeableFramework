package com.joeableframework.admin.modules.designer.convert;

import com.joeableframework.admin.modules.designer.domain.entity.SysReportLink;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysReportLinkConvert {
    SysReportLink toEntity(ReportDefinition.Link source);
    ReportDefinition.Link toDefinition(SysReportLink source);
}
