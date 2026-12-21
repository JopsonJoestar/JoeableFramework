package com.joeableframework.admin.modules.designer.convert;

import com.joeableframework.admin.modules.designer.domain.dto.record.SysReportRow;
import com.joeableframework.admin.modules.designer.domain.entity.SysReport;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysReportConvert {
    SysReport toEntity(ReportDefinition source);
    ReportDefinition toDefinition(SysReport source);
    SysReportRow toRow(SysReport source);
}
