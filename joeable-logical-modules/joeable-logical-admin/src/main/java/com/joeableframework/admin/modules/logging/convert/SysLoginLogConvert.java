package com.joeableframework.admin.modules.logging.convert;

import com.joeableframework.admin.modules.logging.domain.dto.result.SysLoginLogDetail;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLoginLogRow;
import com.joeableframework.admin.modules.logging.domain.entity.SysLoginLog;
import com.joeableframework.admin.modules.system.domain.audit.LoginAuditContext;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper
public interface SysLoginLogConvert {

    @BeanMapping(unmappedTargetPolicy = ReportingPolicy.IGNORE)
    SysLoginLog toEntity(LoginAuditContext audit);

    SysLoginLogRow toRow(SysLoginLog log);

    SysLoginLogDetail toDetail(SysLoginLog log);
}
