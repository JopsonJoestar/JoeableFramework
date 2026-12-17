package com.joeableframework.admin.modules.logging.facade.impl;

import com.joeableframework.admin.modules.logging.convert.SysLogConvert;
import com.joeableframework.admin.modules.logging.domain.dto.param.SysLogPageQuery;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLogDetail;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLogRow;
import com.joeableframework.admin.modules.logging.domain.entity.SysLog;
import com.joeableframework.admin.modules.logging.facade.ISysLogFacade;
import com.joeableframework.admin.modules.logging.service.ISysLogService;
import com.joeableframework.admin.modules.rights.convert.AdminNameContext;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class SysLogFacade implements ISysLogFacade {

    private final ISysLogService sysLogService;
    private final ISysUserService sysUserService;
    private final SysLogConvert sysLogConvert;

    @Override
    public PageResult<SysLogRow> doPageGrid(SysLogPageQuery query) {
        var page = sysLogService.listPage(query);
        var ids = page.getItems().stream().map(SysLog::getOperatorId).toList();
        var names = AdminNameContext.forUsers(sysUserService.listDisplayByIds(ids));
        return new PageResult<>(sysLogConvert.toRows(page.getItems(), names), page.getTotal());
    }

    @Override
    public SysLogDetail doGetById(String sysLogId) {
        var log = sysLogService.getOptById(sysLogId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        var operator = sysUserService.getDisplayById(log.getOperatorId());
        return sysLogConvert.toDetail(log, AdminNameContext.forUsers(Stream.ofNullable(operator).toList()));
    }
}
