package com.joeableframework.admin.modules.logging.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.logging.domain.dto.param.SysLogPageQuery;
import com.joeableframework.admin.modules.logging.domain.entity.SysLog;
import com.joeableframework.admin.modules.logging.mapper.SysLogMapper;
import com.joeableframework.admin.modules.logging.service.ISysLogService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class SysLogService extends CrudService<SysLogMapper, SysLog> implements ISysLogService {

    @Override
    public PageResult<SysLog> listPage(SysLogPageQuery query) {
        var filter = Wrappers.<SysLog>lambdaQuery()
                .select(SysLog::getSysLogId, SysLog::getModuleName, SysLog::getOperationName, SysLog::getOperatorId,
                        SysLog::getOperationTime, SysLog::getDurationMs, SysLog::getSuccess)
                .like(StrUtil.isNotEmpty(query.getModuleName()), SysLog::getModuleName, query.getModuleName())
                .like(StrUtil.isNotEmpty(query.getOperationName()), SysLog::getOperationName, query.getOperationName())
                .eq(query.getSuccess() != null, SysLog::getSuccess, query.getSuccess())
                .eq(StrUtil.isNotEmpty(query.getBusinessId()), SysLog::getBusinessId, query.getBusinessId())
                .eq(StrUtil.isNotEmpty(query.getTraceId()), SysLog::getTraceId, query.getTraceId())
                .ge(query.getStartTime() != null, SysLog::getOperationTime, query.getStartTime())
                .lt(query.getEndTime() != null, SysLog::getOperationTime, query.getEndTime())
                .orderByDesc(SysLog::getOperationTime, SysLog::getSysLogId);
        return listPage(query, filter);
    }
}
