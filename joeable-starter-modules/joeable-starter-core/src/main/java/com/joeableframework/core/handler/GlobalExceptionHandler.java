package com.joeableframework.core.handler;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import org.jspecify.annotations.Nullable;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MissingRequestValueException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public @Nullable ResponseEntity<Object> handleBusinessException(BusinessException exception, WebRequest request) {
        return super.handleExceptionInternal(exception, R.fail(exception.getCode(), exception.getMessage()),
                HttpHeaders.EMPTY, HttpStatus.OK, request);
    }

    @ExceptionHandler(Exception.class)
    public @Nullable ResponseEntity<Object> handleOtherException(Exception exception, WebRequest request) throws Exception {
        Exception responseException = null;
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Throwable cause = exception; cause != null && visited.add(cause); cause = cause.getCause()) {
            if (AnnotatedElementUtils.hasAnnotation(cause.getClass(), ResponseStatus.class)) {
                throw exception;
            }
            if (responseException == null && cause instanceof Exception candidate && candidate instanceof ErrorResponse) {
                responseException = candidate;
            }
        }
        if (responseException instanceof ErrorResponse errorResponse) {
            return handleExceptionInternal(responseException, null, errorResponse.getHeaders(),
                    errorResponse.getStatusCode(), request);
        }
        logger.error("Unhandled Spring MVC exception", exception);
        return super.handleExceptionInternal(exception, R.fail(ResultCode.UNKNOWN_ERROR), HttpHeaders.EMPTY,
                HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleExceptionInternal(Exception exception, @Nullable Object body,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Object responseBody = status.isError() ? R.fail(resolveResultCode(exception, status)) : body;
        ResponseEntity<Object> response = super.handleExceptionInternal(exception, responseBody, headers, status, request);
        if (response != null && status.value() == HttpStatus.NOT_ACCEPTABLE.value()) {
            return ResponseEntity.status(status).headers(response.getHeaders()).build();
        }
        return response;
    }

    private static ResultCode resolveResultCode(Exception exception, HttpStatusCode status) {
        if (status.is5xxServerError()) {
            return ResultCode.INTERNAL_ERROR;
        }
        return switch (status.value()) {
            case 400 -> exception instanceof MissingRequestValueException
                    || exception instanceof MissingServletRequestPartException
                    ? ResultCode.REQUIRED_ARGUMENT_MISSING : ResultCode.INVALID_ARGUMENT;
            case 401 -> ResultCode.UNAUTHENTICATED;
            case 403 -> ResultCode.FORBIDDEN;
            case 404 -> ResultCode.RESOURCE_NOT_FOUND;
            case 409 -> ResultCode.RESOURCE_CONFLICT;
            default -> ResultCode.INVALID_ARGUMENT;
        };
    }
}
