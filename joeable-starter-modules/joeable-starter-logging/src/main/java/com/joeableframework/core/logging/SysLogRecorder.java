package com.joeableframework.core.logging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskExecutor;

import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
public final class SysLogRecorder {

    private static final long WARNING_INTERVAL_NANOS = TimeUnit.MINUTES.toNanos(1);

    private final TaskExecutor executor;
    private final ISysLogRecordService recordService;
    private final AtomicLong nextRejectionWarning = new AtomicLong(System.nanoTime());
    private final AtomicLong nextSaveFailureWarning = new AtomicLong(System.nanoTime());

    public SysLogRecorder(TaskExecutor executor, ISysLogRecordService recordService) {
        this.executor = executor;
        this.recordService = recordService;
    }

    /** Submits a completed operation record for asynchronous persistence. */
    public void record(SysLogRecord record) {
        try {
            executor.execute(() -> {
                try {
                    recordService.save(record);
                } catch (RuntimeException failure) {
                    if (canWarn(nextSaveFailureWarning)) {
                        log.warn("Could not save operation log ({})", failure.getClass().getName());
                    }
                }
            });
        } catch (RejectedExecutionException rejected) {
            if (canWarn(nextRejectionWarning)) {
                log.warn("Operation log executor rejected a record");
            }
        }
    }

    private static boolean canWarn(AtomicLong nextWarning) {
        long now = System.nanoTime();
        long next = nextWarning.get();
        return now - next >= 0 && nextWarning.compareAndSet(next, now + WARNING_INTERVAL_NANOS);
    }
}
