package com.joeableframework.core.domain.result;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 通用业务状态码。HTTP 状态由 Web 层独立处理。
 * <ul>
 *     <li>0：成功</li>
 *     <li>1000–1999：请求参数与校验</li>
 *     <li>2000–2999：身份认证与权限</li>
 *     <li>3000–3999：业务规则与资源状态</li>
 *     <li>4000–4999：外部依赖</li>
 *     <li>5000–5999：本系统处理异常</li>
 *     <li>9000：未归类异常兜底</li>
 * </ul>
 * <p>1000–5999 的每段前 100 个号码留给 Core 通用码。应用在所属号段的其余部分分配业务码，
 * 并保证应用内唯一。例如，可将 3101 分配给订单不存在。</p>
 * <p>1–999、6000–8999 和 9001 以上暂留待分配。</p>
 */
@Getter
@RequiredArgsConstructor
public enum ResultCode {

    SUCCESS(0, "调用成功"),

    INVALID_ARGUMENT(1000, "请求参数无效"),
    REQUIRED_ARGUMENT_MISSING(1001, "缺少必填参数"),

    /** 请求缺少有效的身份凭证，客户端需要重新认证。 */
    UNAUTHENTICATED(2000, "未登录或登录已失效"),
    /** 凭证有效，但缺少可用的权限身份或当前操作权限。 */
    FORBIDDEN(2001, "权限不足"),

    BUSINESS_RULE_VIOLATION(3000, "当前操作不符合业务规则"),
    RESOURCE_NOT_FOUND(3001, "资源不存在"),
    RESOURCE_CONFLICT(3002, "资源状态冲突"),

    DEPENDENCY_ERROR(4000, "依赖服务调用失败"),
    DEPENDENCY_TIMEOUT(4001, "依赖服务调用超时"),

    INTERNAL_ERROR(5000, "系统处理失败"),
    SERVICE_UNAVAILABLE(5001, "服务暂不可用"),

    UNKNOWN_ERROR(9000, "系统异常，请稍后重试");

    private final int code;
    private final String message;
}
