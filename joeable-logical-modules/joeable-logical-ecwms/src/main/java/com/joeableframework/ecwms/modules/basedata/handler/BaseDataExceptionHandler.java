package com.joeableframework.ecwms.modules.basedata.handler;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import org.springframework.core.annotation.Order;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(0)
@RestControllerAdvice(basePackages = "com.joeableframework.ecwms.modules.basedata")
public class BaseDataExceptionHandler {

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public R<Void> handleConflict() {
        return R.fail(ResultCode.CONCURRENT_MODIFICATION);
    }
}
