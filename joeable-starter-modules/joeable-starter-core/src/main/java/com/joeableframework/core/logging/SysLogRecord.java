package com.joeableframework.core.logging;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Value;
import org.springframework.util.Assert;

import java.time.LocalDateTime;
import java.util.Objects;

@Value
@Schema(description = "系统操作日志快照")
public class SysLogRecord {

    @Schema(description = "业务模块名称", example = "权限")
    String moduleName;

    @Schema(description = "操作名称", example = "修改角色", requiredMode = Schema.RequiredMode.REQUIRED)
    String operationName;

    @Schema(description = "业务对象标识")
    String businessId;

    @Schema(description = "执行操作时的登录用户 ID")
    String operatorId;

    @Schema(description = "操作开始时间，UTC", requiredMode = Schema.RequiredMode.REQUIRED)
    LocalDateTime operationTime;

    @Schema(description = "业务执行耗时，毫秒", example = "25", requiredMode = Schema.RequiredMode.REQUIRED)
    Long durationMs;

    @Schema(description = "业务阶段耗时报表")
    String durationReport;

    @Schema(description = "HTTP 请求方法", example = "PUT")
    String httpMethod;

    @Schema(description = "MVC 路由模板", example = "/roles/{roleId}")
    String routePattern;

    @Schema(description = "操作是否成功", requiredMode = Schema.RequiredMode.REQUIRED)
    Boolean success;

    @Schema(description = "业务返回码", example = "0")
    Integer businessResultCode;

    @Schema(description = "HTTP 状态码", example = "200")
    Integer httpStatusCode;

    @Schema(description = "异常类全名")
    String exceptionType;

    @Schema(description = "链路追踪标识")
    String traceId;

    @Builder
    SysLogRecord(String moduleName, String operationName, String businessId, String operatorId,
            LocalDateTime operationTime, Long durationMs, String durationReport, String httpMethod,
            String routePattern, Boolean success, Integer businessResultCode, Integer httpStatusCode,
            String exceptionType, String traceId) {
        Assert.hasText(operationName, "operationName must not be blank");
        this.moduleName = moduleName;
        this.operationName = operationName;
        this.businessId = businessId;
        this.operatorId = operatorId;
        this.operationTime = Objects.requireNonNull(operationTime, "operationTime");
        this.durationMs = Objects.requireNonNull(durationMs, "durationMs");
        this.durationReport = durationReport;
        this.httpMethod = httpMethod;
        this.routePattern = routePattern;
        this.success = Objects.requireNonNull(success, "success");
        this.businessResultCode = businessResultCode;
        this.httpStatusCode = httpStatusCode;
        this.exceptionType = exceptionType;
        this.traceId = traceId;
    }
}
