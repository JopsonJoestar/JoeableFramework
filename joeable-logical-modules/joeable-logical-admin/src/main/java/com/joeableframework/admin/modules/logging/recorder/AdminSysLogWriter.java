package com.joeableframework.admin.modules.logging.recorder;

import com.joeableframework.admin.modules.logging.convert.SysLogConvert;
import com.joeableframework.admin.modules.logging.service.ISysLogService;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.logging.ISysLogRecordService;
import com.joeableframework.core.logging.SysLogRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminSysLogWriter implements ISysLogRecordService {

    private final ISysLogService sysLogService;
    private final SysLogConvert sysLogConvert;

    @Override
    public void save(SysLogRecord record) {
        if (!sysLogService.save(sysLogConvert.toEntity(record))) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
    }
}
