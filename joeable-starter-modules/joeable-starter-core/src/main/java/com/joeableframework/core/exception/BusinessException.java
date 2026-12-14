package com.joeableframework.core.exception;

import com.joeableframework.core.domain.result.ResultCode;
import lombok.Getter;

import java.io.Serial;

@Getter
public class BusinessException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final ResultCode resultCode;

    public BusinessException(ResultCode resultCode) {
        this(resultCode, resultCode.getMessage());
    }

    public BusinessException(ResultCode resultCode, String message) {
        super(message);
        this.resultCode = resultCode.requireFailure();
    }

    public int getCode() {
        return resultCode.getCode();
    }
}
