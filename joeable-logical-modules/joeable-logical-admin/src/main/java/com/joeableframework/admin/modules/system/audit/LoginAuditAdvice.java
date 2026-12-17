package com.joeableframework.admin.modules.system.audit;

import com.joeableframework.admin.common.enums.LoginEventTypeEnum;
import com.joeableframework.admin.common.enums.LoginReasonEnum;
import com.joeableframework.admin.common.enums.LoginStatusEnum;
import com.joeableframework.admin.modules.system.controller.LoginController;
import com.joeableframework.admin.modules.system.domain.audit.LoginAuditContext;
import com.joeableframework.admin.modules.system.domain.dto.result.LoginResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.regex.Pattern;

@Slf4j
@ControllerAdvice
@RequiredArgsConstructor
public class LoginAuditAdvice implements ResponseBodyAdvice<Object> {

    // 仅提取已知标识和数字版本，不保存原始请求头。
    private static final Pattern BROWSER = Pattern.compile(
            "(Edg(?:A|iOS)?|OPR|Firefox|FxiOS|Chrome|CriOS|Version)/([0-9]+(?:[.][0-9]+){0,4})");

    private final LoginAuditRecorder loginAuditRecorder;

    @Override
    public boolean supports(MethodParameter type, Class<? extends HttpMessageConverter<?>> converter) {
        return type.getContainingClass() == LoginController.class || type.hasMethodAnnotation(ExceptionHandler.class);
    }

    // 在登录事务结束、异常已转换为标准业务码后采集，内部重试和等待选身份不产生记录。
    @Override
    public @Nullable Object beforeBodyWrite(@Nullable Object body, MethodParameter type, MediaType mediaType,
                                            Class<? extends HttpMessageConverter<?>> converter,
                                            ServerHttpRequest request, ServerHttpResponse response) {
        if (!(body instanceof R<?> result) || !(request instanceof ServletServerHttpRequest servlet)) {
            return body;
        }
        var http = servlet.getServletRequest();
        if (!(http.getAttribute(LoginAuditContext.class.getName()) instanceof LoginAuditContext audit)) {
            return body;
        }
        http.removeAttribute(LoginAuditContext.class.getName());
        if (result.getData() instanceof LoginResult login && login.getStatus() == LoginStatusEnum.SELECT_RIGHTS) {
            return body;
        }
        try {
            audit.setLoginTime(LocalDateTime.now(ZoneOffset.UTC));
            audit.setTraceId(MDC.get("traceId"));
            audit.setResultCode(result.getCode());
            if (result.getCode() == ResultCode.SUCCESS.getCode()) {
                if (audit.getReason() == LoginReasonEnum.SIGNED_OUT) {
                    audit.setLoginEventType(LoginEventTypeEnum.LOGOUT);
                } else {
                    audit.setLoginEventType(LoginEventTypeEnum.LOGIN_SUCCESS);
                    audit.setReason(LoginReasonEnum.AUTHENTICATED);
                }
            } else {
                audit.setLoginEventType(LoginEventTypeEnum.LOGIN_FAILURE);
                if (result.getCode() == ResultCode.VERSION_CONFLICT.getCode()) {
                    audit.setReason(LoginReasonEnum.VERSION_CONFLICT);
                } else if (result.getCode() == ResultCode.SERVICE_UNAVAILABLE.getCode()) {
                    audit.setReason(LoginReasonEnum.STORAGE_UNAVAILABLE);
                } else if (audit.getReason() == null || result.getCode() >= 5000) {
                    audit.setReason(LoginReasonEnum.SYSTEM_ERROR);
                }
            }
            String agent = http.getHeader(HttpHeaders.USER_AGENT);
            if (agent != null) {
                captureClient(audit, agent);
            }
            loginAuditRecorder.record(audit);
        } catch (RuntimeException failure) {
            log.warn("Login audit collection failed, traceId={}, type={}", audit.getTraceId(), failure.getClass().getName());
        }
        return body;
    }

    private static void captureClient(LoginAuditContext audit, String agent) {
        var browser = BROWSER.matcher(agent);
        while (browser.find()) {
            String name = switch (browser.group(1)) {
                case "Edg", "EdgA", "EdgiOS" -> "Edge";
                case "OPR" -> "Opera";
                case "Firefox", "FxiOS" -> "Firefox";
                case "Chrome", "CriOS" -> "Chrome";
                default -> agent.contains("Safari/") ? "Safari" : null;
            };
            if (name != null && browser.group(2).length() <= 64) {
                audit.setBrowser(name + " " + browser.group(2));
            }
        }
        if (agent.contains("Android")) {
            audit.setOperatingSystem("Android");
        } else if (agent.contains("iPhone") || agent.contains("iPad") || agent.contains("iPod")) {
            audit.setOperatingSystem("iOS");
        } else if (agent.contains("Windows")) {
            audit.setOperatingSystem("Windows");
        } else if (agent.contains("Macintosh")) {
            audit.setOperatingSystem("macOS");
        } else if (agent.contains("CrOS")) {
            audit.setOperatingSystem("ChromeOS");
        } else if (agent.contains("Linux")) {
            audit.setOperatingSystem("Linux");
        }
    }
}
