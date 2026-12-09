package com.joeableframework.core.logging;

@FunctionalInterface
public interface ISysLogRecordService {

    /** Persists the record synchronously on the log worker thread. */
    void save(SysLogRecord record);
}
