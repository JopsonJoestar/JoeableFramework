package com.joeableframework.admin.modules.logging.convert;

import com.joeableframework.admin.modules.logging.domain.dto.result.SysLogDetail;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLogRow;
import com.joeableframework.admin.modules.logging.domain.entity.SysLog;
import com.joeableframework.admin.modules.rights.convert.AdminNameContext;
import com.joeableframework.admin.modules.rights.convert.AdminQualifier;
import com.joeableframework.admin.modules.rights.convert.qualifier.SysUserCode;
import com.joeableframework.admin.modules.rights.convert.qualifier.SysUserName;
import com.joeableframework.core.logging.SysLogRecord;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(uses = AdminQualifier.class)
public interface SysLogConvert {

    @Mapping(target = "operatorName", source = "operatorId", qualifiedBy = SysUserName.class)
    @Mapping(target = "operatorCode", source = "operatorId", qualifiedBy = SysUserCode.class)
    SysLogRow toRow(SysLog log, @Context AdminNameContext context);

    List<SysLogRow> toRows(List<SysLog> logs, @Context AdminNameContext context);

    @Mapping(target = "operatorName", source = "operatorId", qualifiedBy = SysUserName.class)
    @Mapping(target = "operatorCode", source = "operatorId", qualifiedBy = SysUserCode.class)
    SysLogDetail toDetail(SysLog log, @Context AdminNameContext context);

    @Mapping(target = "resultCode", source = "businessResultCode")
    @Mapping(target = "sysLogId", ignore = true)
    @Mapping(target = "createId", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateId", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    SysLog toEntity(SysLogRecord record);
}
