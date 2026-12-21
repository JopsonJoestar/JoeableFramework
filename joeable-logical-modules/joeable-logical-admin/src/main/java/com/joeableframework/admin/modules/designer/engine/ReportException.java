package com.joeableframework.admin.modules.designer.engine;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.domain.result.ResultCode;

/** 保留报表计算的失败原因与对外业务码。 */
public final class ReportException extends BusinessException {
    public ReportException(String message) {
        super(ResultCode.BUSINESS_RULE_VIOLATION, message);
    }

    public ReportException(String message, Throwable cause) {
        this(message);
        initCause(cause);
    }

    public ReportException(ResultCode code, String message, Throwable cause) {
        super(code, message);
        initCause(cause);
    }
}
