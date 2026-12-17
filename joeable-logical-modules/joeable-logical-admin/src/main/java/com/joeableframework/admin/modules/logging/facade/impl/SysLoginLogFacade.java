package com.joeableframework.admin.modules.logging.facade.impl;

import com.joeableframework.admin.modules.logging.convert.SysLoginLogConvert;
import com.joeableframework.admin.modules.logging.domain.dto.param.SysLoginLogPageQuery;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLoginLogDetail;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLoginLogRow;
import com.joeableframework.admin.modules.logging.facade.ISysLoginLogFacade;
import com.joeableframework.admin.modules.logging.service.ISysLoginLogService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SysLoginLogFacade implements ISysLoginLogFacade {

    private final ISysLoginLogService sysLoginLogService;
    private final SysLoginLogConvert sysLoginLogConvert;

    @Override
    public PageResult<SysLoginLogRow> doPageGrid(SysLoginLogPageQuery query) {
        var logs = sysLoginLogService.listPage(query);
        return new PageResult<>(logs.getItems().stream().map(sysLoginLogConvert::toRow).toList(), logs.getTotal());
    }

    @Override
    public SysLoginLogDetail doGetById(String sysLoginLogId) {
        return sysLoginLogService.getOptById(sysLoginLogId)
                .map(sysLoginLogConvert::toDetail)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
    }
}
