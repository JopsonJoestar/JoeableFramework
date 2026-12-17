package com.joeableframework.admin.modules.system.convert;

import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.system.domain.audit.LoginAuditContext;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper
public interface LoginAuditConvert {

    @BeanMapping(unmappedTargetPolicy = ReportingPolicy.IGNORE)
    void captureRights(SysRightsDetail rights, @MappingTarget LoginAuditContext audit);
}
