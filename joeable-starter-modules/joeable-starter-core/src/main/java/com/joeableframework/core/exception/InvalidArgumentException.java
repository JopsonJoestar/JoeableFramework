package com.joeableframework.core.exception;

import com.joeableframework.core.domain.result.ValidationError;
import lombok.Getter;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.Serial;

/** 主动报告请求参数错误。提示会直接返回给调用方，不能包含请求原值或内部异常。 */
@Getter
public class InvalidArgumentException extends ResponseStatusException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final ValidationError error;

    public InvalidArgumentException(@Nullable String field, String message) {
        this(new ValidationError(field, message));
    }

    public InvalidArgumentException(ValidationError error) {
        super(HttpStatus.BAD_REQUEST);
        this.error = error;
    }
}
