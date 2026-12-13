package com.joeableframework.core.handler;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.domain.result.ValidationError;
import com.joeableframework.core.domain.result.ValidationResult;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.exception.InvalidArgumentException;
import com.joeableframework.core.exception.ServiceUnavailableException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.CodePointLength;
import org.jspecify.annotations.Nullable;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.Order;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingRequestValueException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;

import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    // 同一字段可能命中多个约束，优先提示必填，其次是长度，最后是格式。
    private static final Comparator<ConstraintViolation<?>> PRIORITY = Comparator
            .<ConstraintViolation<?>>comparingInt(violation -> {
                var constraint = violation.getConstraintDescriptor().getAnnotation();
                if (constraint instanceof NotNull || constraint instanceof NotEmpty || constraint instanceof NotBlank) {
                    return 0;
                }
                return constraint instanceof Size || constraint instanceof CodePointLength ? 1 : 2;
            })
            .thenComparing(ConstraintViolation::getMessageTemplate);

    @ExceptionHandler(BusinessException.class)
    public @Nullable ResponseEntity<Object> handleBusinessException(BusinessException exception, WebRequest request) {
        return super.handleExceptionInternal(exception, R.fail(exception.getCode(), exception.getMessage()),
                HttpHeaders.EMPTY, HttpStatus.OK, request);
    }

    @ExceptionHandler(ServiceUnavailableException.class)
    public ResponseEntity<R<Void>> handleServiceUnavailableException(ServiceUnavailableException exception) {
        logger.warn("Service unavailable", exception);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .cacheControl(CacheControl.noStore())
                .body(R.fail(ResultCode.SERVICE_UNAVAILABLE));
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
        Object responseBody = body;
        if (status.isError()) {
            R<ValidationResult> failure = R.fail(resolveResultCode(exception, status));
            if (status.value() == HttpStatus.BAD_REQUEST.value()) {
                List<ValidationError> errors = requestErrors(exception);
                if (!errors.isEmpty()) {
                    failure.setData(new ValidationResult(errors));
                }
            }
            responseBody = failure;
        }
        ResponseEntity<Object> response = super.handleExceptionInternal(exception, responseBody, headers, status, request);
        if (response != null && exception instanceof InvalidArgumentException) {
            return ResponseEntity.status(status).headers(response.getHeaders()).cacheControl(CacheControl.noStore())
                    .body(responseBody);
        }
        if (response != null && status.value() == HttpStatus.NOT_ACCEPTABLE.value()) {
            return ResponseEntity.status(status).headers(response.getHeaders()).build();
        }
        return response;
    }

    private static List<ValidationError> requestErrors(Exception exception) {
        if (exception instanceof InvalidArgumentException invalid) {
            return List.of(invalid.getError());
        }
        if (exception instanceof MissingRequestValueException || exception instanceof MissingServletRequestPartException) {
            String field = switch (exception) {
                case MissingServletRequestParameterException missing -> missing.getParameterName();
                case MissingServletRequestPartException missing -> missing.getRequestPartName();
                case MissingRequestHeaderException missing -> missing.getHeaderName();
                default -> null;
            };
            return List.of(new ValidationError(field, "缺少必填参数"));
        }
        if (exception instanceof MethodArgumentTypeMismatchException mismatch) {
            return List.of(new ValidationError(mismatch.getName(), "参数类型或格式不正确"));
        }
        if (exception instanceof HttpMessageNotReadableException unreadable) {
            String field = unreadable.getCause() instanceof JacksonException json ? jsonFieldPath(json) : null;
            return List.of(new ValidationError(field, field == null ? "请求体缺失或格式不正确" : "字段值或类型不正确"));
        }

        Map<String, ConstraintViolation<?>> violations = new TreeMap<>(Comparator.nullsLast(Comparator.naturalOrder()));
        if (exception instanceof MethodArgumentNotValidException invalid) {
            collectBindingErrors(invalid.getBindingResult(), violations);
        } else if (exception instanceof HandlerMethodValidationException invalid) {
            for (var result : invalid.getParameterValidationResults()) {
                if (result instanceof ParameterErrors errors) {
                    collectBindingErrors(errors, violations);
                    continue;
                }
                var parameter = result.getMethodParameter();
                RequestParam param = parameter.getParameterAnnotation(RequestParam.class);
                RequestHeader header = parameter.getParameterAnnotation(RequestHeader.class);
                String field = parameter.getParameterName();
                if (param != null && !param.name().isEmpty()) {
                    field = param.name();
                } else if (header != null && !header.name().isEmpty()) {
                    field = header.name();
                }
                if (field != null && result.getContainerIndex() != null) {
                    field += "[" + result.getContainerIndex() + "]";
                }
                for (var error : result.getResolvableErrors()) {
                    addViolation(violations, field, result.unwrap(error, ConstraintViolation.class));
                }
            }
            if (!invalid.getCrossParameterValidationResults().isEmpty()) {
                violations.put(null, null);
            }
        }
        return violations.entrySet().stream()
                .map(entry -> new ValidationError(entry.getKey(), validationMessage(entry.getValue())))
                .toList();
    }

    private static void collectBindingErrors(Errors errors, Map<String, ConstraintViolation<?>> violations) {
        for (var error : errors.getAllErrors()) {
            String field = error instanceof FieldError fieldError ? fieldError.getField() : null;
            if (error.contains(ConstraintViolation.class)) {
                addViolation(violations, field, error.unwrap(ConstraintViolation.class));
            } else {
                // 绑定失败时保留字段路径，不向客户端返回包含原值的转换错误。
                violations.put(field, null);
            }
        }
    }

    private static void addViolation(Map<String, ConstraintViolation<?>> violations, @Nullable String field,
                                     ConstraintViolation<?> violation) {
        ConstraintViolation<?> previous = violations.get(field);
        if (!violations.containsKey(field) || previous != null && PRIORITY.compare(violation, previous) < 0) {
            violations.put(field, violation);
        }
    }

    private static String validationMessage(@Nullable ConstraintViolation<?> violation) {
        if (violation == null) {
            return "参数类型或格式不正确";
        }
        // 只使用注解声明的固定提示，避免插值结果包含密码、被拒绝的原值或正则表达式。
        var descriptor = violation.getConstraintDescriptor();
        if (descriptor.getAttributes().get("message") instanceof String message
                && !message.isBlank() && !message.contains("{")) {
            return message;
        }
        return switch (descriptor.getAnnotation()) {
            case NotNull ignored -> "必填项不能为空";
            case NotBlank ignored -> "不能为纯空白或空值";
            case NotEmpty ignored -> "内容不能为空";
            case Email ignored -> "邮箱格式不正确";
            case Size size when size.min() == 0 -> "长度不能超过 " + size.max();
            case Size size when size.max() == Integer.MAX_VALUE -> "长度不能小于 " + size.min();
            case Size size -> "长度必须在 " + size.min() + " 到 " + size.max() + " 之间";
            case Min min -> "不能小于 " + min.value();
            case Max max -> "不能大于 " + max.value();
            default -> "字段值或格式不正确";
        };
    }

    private static @Nullable String jsonFieldPath(JacksonException exception) {
        StringBuilder path = new StringBuilder();
        for (var reference : exception.getPath()) {
            if (reference.getIndex() >= 0) {
                path.append('[').append(reference.getIndex()).append(']');
            } else if (reference.getPropertyName() != null) {
                if (!path.isEmpty()) {
                    path.append('.');
                }
                path.append(reference.getPropertyName());
            }
        }
        return path.isEmpty() ? null : path.toString();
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
