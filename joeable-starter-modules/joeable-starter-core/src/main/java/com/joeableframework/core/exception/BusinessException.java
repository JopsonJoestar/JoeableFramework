package com.joeableframework.core.exception;

import com.joeableframework.core.domain.result.ResultCode;
import lombok.Getter;

import java.io.Serial;

@Getter
public class BusinessException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final int code;

    public BusinessException(ResultCode resultCode) {
        this(resultCode.getCode(), resultCode.getMessage());
    }

    public BusinessException(int code, String message) {
        super(message);
        if (code == ResultCode.SUCCESS.getCode()) {
            throw new IllegalArgumentException("业务异常状态码不能为成功码 " + code);
        }
        this.code = code;
    }
}
