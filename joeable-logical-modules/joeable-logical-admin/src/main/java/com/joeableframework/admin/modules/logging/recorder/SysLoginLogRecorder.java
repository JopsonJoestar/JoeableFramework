package com.joeableframework.admin.modules.logging.recorder;

import com.joeableframework.admin.modules.logging.convert.SysLoginLogConvert;
import com.joeableframework.admin.modules.logging.domain.entity.SysLoginLog;
import com.joeableframework.admin.modules.logging.service.ISysLoginLogService;
import com.joeableframework.admin.modules.system.audit.LoginAuditRecorder;
import com.joeableframework.admin.modules.system.domain.audit.LoginAuditContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class SysLoginLogRecorder implements LoginAuditRecorder {

    private final TaskExecutor executor;
    private final ISysLoginLogService service;
    private final SysLoginLogConvert sysLoginLogConvert;

    public SysLoginLogRecorder(@Qualifier("sysLoginLogExecutor") TaskExecutor executor, ISysLoginLogService service,
                               SysLoginLogConvert sysLoginLogConvert) {
        this.executor = executor;
        this.service = service;
        this.sysLoginLogConvert = sysLoginLogConvert;
    }

    @Override
    public void record(LoginAuditContext audit) {
        try {
            SysLoginLog snapshot = sysLoginLogConvert.toEntity(audit);
            executor.execute(() -> persist(snapshot));
        } catch (RuntimeException failure) {
            log.warn("Login log submission failed, traceId={}, type={}", audit.getTraceId(), failure.getClass().getName());
        }
    }

    private void persist(SysLoginLog snapshot) {
        try {
            if (!service.save(snapshot)) {
                log.warn("Login log insert returned no rows, traceId={}", snapshot.getTraceId());
            }
        } catch (RuntimeException failure) {
            log.warn("Login log write failed, traceId={}, type={}", snapshot.getTraceId(), failure.getClass().getName());
        }
    }
}
