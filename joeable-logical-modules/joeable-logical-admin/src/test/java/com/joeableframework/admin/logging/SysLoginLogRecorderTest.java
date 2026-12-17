package com.joeableframework.admin.logging;

import com.joeableframework.admin.common.enums.LoginEventTypeEnum;
import com.joeableframework.admin.common.enums.LoginReasonEnum;
import com.joeableframework.admin.modules.logging.convert.SysLoginLogConvert;
import com.joeableframework.admin.modules.logging.domain.entity.SysLoginLog;
import com.joeableframework.admin.modules.logging.recorder.SysLoginLogRecorder;
import com.joeableframework.admin.modules.logging.service.ISysLoginLogService;
import com.joeableframework.admin.modules.system.domain.audit.LoginAuditContext;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.springframework.core.task.TaskExecutor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.concurrent.RejectedExecutionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SysLoginLogRecorderTest {

    private final ISysLoginLogService service = mock(ISysLoginLogService.class);
    private final SysLoginLogConvert convert = Mappers.getMapper(SysLoginLogConvert.class);

    @Test
    void submitsAnIndependentSnapshotBeforeTheRequestCanChange() {
        var tasks = new ArrayList<Runnable>();
        var recorder = new SysLoginLogRecorder(tasks::add, service, convert);
        var audit = new LoginAuditContext();
        audit.setSysUserId("user");
        audit.setSysRightsId("rights");
        audit.setLoginIp("127.0.0.1");
        audit.setLoginEventType(LoginEventTypeEnum.LOGIN_FAILURE);
        audit.setReason(LoginReasonEnum.VERSION_CONFLICT);
        audit.setResultCode(4001);
        audit.setLoginTime(LocalDateTime.of(2026, 1, 2, 3, 4));
        audit.setTraceId("request-trace");
        when(service.save(any(SysLoginLog.class))).thenReturn(true);

        recorder.record(audit);

        verifyNoInteractions(service);
        assertThat(tasks).hasSize(1);
        audit.setSysUserId("other");
        audit.setTraceId(null);
        audit.setReason(LoginReasonEnum.AUTHENTICATED);
        tasks.getFirst().run();

        var saved = ArgumentCaptor.forClass(SysLoginLog.class);
        verify(service).save(saved.capture());
        var row = saved.getValue();
        assertThat(row.getSysUserId()).isEqualTo("user");
        assertThat(row.getSysRightsId()).isEqualTo("rights");
        assertThat(row.getLoginIp()).isEqualTo("127.0.0.1");
        assertThat(row.getLoginEventType()).isEqualTo(LoginEventTypeEnum.LOGIN_FAILURE);
        assertThat(row.getReason()).isEqualTo(LoginReasonEnum.VERSION_CONFLICT);
        assertThat(row.getResultCode()).isEqualTo(4001);
        assertThat(row.getLoginTime()).isEqualTo(audit.getLoginTime());
        assertThat(row.getTraceId()).isEqualTo("request-trace");
    }

    @Test
    void doesNotSubmitWhenConversionFails() {
        var audit = new LoginAuditContext();
        var faulty = mock(SysLoginLogConvert.class);
        when(faulty.toEntity(audit)).thenThrow(new IllegalStateException("conversion failed"));
        var executor = mock(TaskExecutor.class);
        var recorder = new SysLoginLogRecorder(executor, service, faulty);

        assertThatCode(() -> recorder.record(audit)).doesNotThrowAnyException();
        verify(faulty).toEntity(audit);
        verifyNoInteractions(executor, service);
    }

    @Test
    void doesNotFallBackToSynchronousWritesWhenQueueIsFull() {
        var recorder = new SysLoginLogRecorder(task -> {
            throw new RejectedExecutionException();
        }, service, convert);

        assertThatCode(() -> recorder.record(new LoginAuditContext())).doesNotThrowAnyException();
        verifyNoInteractions(service);
    }

    @Test
    void isolatesWriteFailuresInTheWorkerWithoutRetrying() {
        var tasks = new ArrayList<Runnable>();
        var recorder = new SysLoginLogRecorder(tasks::add, service, convert);
        when(service.save(any(SysLoginLog.class))).thenReturn(false).thenThrow(new IllegalStateException("write failed"));
        recorder.record(new LoginAuditContext());
        recorder.record(new LoginAuditContext());

        assertThat(tasks).hasSize(2);
        assertThatCode(() -> tasks.forEach(Runnable::run)).doesNotThrowAnyException();
        verify(service, times(2)).save(any(SysLoginLog.class));
    }
}
