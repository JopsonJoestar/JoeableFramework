package com.joeableframework.admin.modules.system.controller;

import com.joeableframework.admin.modules.system.session.LoginSessionUnavailableException;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class LoginExceptionHandler {

    @ExceptionHandler(LoginSessionUnavailableException.class)
    public ResponseEntity<R<Void>> handleSessionUnavailable(LoginSessionUnavailableException failure) {
        log.warn("Login session storage is unavailable", failure);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).cacheControl(CacheControl.noStore())
                .body(R.fail(ResultCode.SERVICE_UNAVAILABLE));
    }
}
