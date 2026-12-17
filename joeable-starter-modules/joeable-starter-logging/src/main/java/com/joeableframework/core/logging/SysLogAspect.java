package com.joeableframework.core.logging;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.security.LoginUserIdProvider;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.MDC;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StopWatch;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Aspect
@Slf4j
public class SysLogAspect {

    private final SysLogRecorder recorder;
    private final LoginUserIdProvider loginUserIdProvider;

    public SysLogAspect(SysLogRecorder recorder, LoginUserIdProvider loginUserIdProvider) {
        this.recorder = recorder;
        this.loginUserIdProvider = loginUserIdProvider;
    }

    @Around(value = "@annotation(operation)", argNames = "invocation,operation")
    public Object logOperation(ProceedingJoinPoint invocation, SysLog operation) throws Throwable {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return invocation.proceed();
        }
        String operationName = operation.value();
        if (!StringUtils.hasText(operationName)) {
            log.warn("Skipping operation log with a blank operation name ({})", invocation.getSignature().toShortString());
            return invocation.proceed();
        }

        HttpServletRequest request = attributes.getRequest();
        var record = SysLogRecord.builder()
                .operationName(operationName)
                .moduleName(operation.module().isBlank() ? null : operation.module())
                .operationTime(LocalDateTime.now(ZoneOffset.UTC))
                .operatorId(currentOperatorId())
                .httpMethod(request.getMethod())
                .routePattern(Objects.toString(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE), null))
                .traceId(MDC.get("traceId"));

        StopWatch stopWatch = new StopWatch();
        StopWatch stageWatch = new StopWatch("业务阶段");
        Object result;
        try (var ignored = SysLogTimer.bind(stageWatch)) {
            stopWatch.start();
            try {
                result = invocation.proceed();
            } finally {
                stopWatch.stop();
            }
        } catch (Throwable failure) {
            recordDuration(record, stopWatch, stageWatch);
            if (failure instanceof BusinessException businessException) {
                record.businessResultCode(businessException.getCode());
            }
            recorder.record(record
                    .success(false)
                    .exceptionType(failure.getClass().getName())
                    .build());
            throw failure;
        }

        recordDuration(record, stopWatch, stageWatch);
        ResponseEntity<?> responseEntity = result instanceof ResponseEntity<?> entity ? entity : null;
        Object body = responseEntity != null ? responseEntity.getBody() : result;
        HttpStatusCode httpStatus = responseStatus(attributes, responseEntity);

        boolean success = httpStatus == null || !httpStatus.isError();
        if (httpStatus != null) {
            record.httpStatusCode(httpStatus.value());
        }
        if (body instanceof R<?> businessResult) {
            Integer resultCode = businessResult.getCode();
            record.businessResultCode(resultCode);
            success = success && Objects.equals(resultCode, ResultCode.SUCCESS.getCode());
        }
        recorder.record(record.success(success).build());
        return result;
    }

    private static void recordDuration(SysLogRecord.SysLogRecordBuilder record, StopWatch stopWatch,
            StopWatch stageWatch) {
        record.durationMs(stopWatch.getTotalTimeMillis());
        if (stageWatch.getTaskCount() > 0) {
            record.durationReport(stageWatch.prettyPrint(TimeUnit.MILLISECONDS));
        }
    }

    private static HttpStatusCode responseStatus(ServletRequestAttributes attributes, ResponseEntity<?> responseEntity) {
        ResponseStatus annotation = null;
        if (attributes.getRequest().getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE)
                instanceof HandlerMethod handler) {
            annotation = handler.getMethodAnnotation(ResponseStatus.class);
            if (annotation == null) {
                annotation = AnnotatedElementUtils.findMergedAnnotation(handler.getBeanType(), ResponseStatus.class);
            }
        }
        // MVC applies @ResponseStatus after the controller returns and sends an error when a reason is declared.
        if (responseEntity != null && (annotation == null || !StringUtils.hasText(annotation.reason()))) {
            return responseEntity.getStatusCode();
        }
        if (annotation != null) {
            return annotation.code();
        }
        HttpServletResponse response = attributes.getResponse();
        return response != null ? HttpStatusCode.valueOf(response.getStatus()) : null;
    }

    private String currentOperatorId() {
        if (loginUserIdProvider == null) {
            return null;
        }
        try {
            return loginUserIdProvider.getLoginUserId().orElse(null);
        } catch (RuntimeException failure) {
            log.warn("Could not resolve operation log operator ({})", failure.getClass().getName());
            return null;
        }
    }
}
