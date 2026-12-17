package com.joeableframework.admin.modules.logging.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "操作日志详情")
public class SysLogDetail {

    @Schema(description = "操作日志主键")
    private String sysLogId;

    @Schema(description = "业务模块")
    private String moduleName;

    @Schema(description = "操作名称")
    private String operationName;

    @Schema(description = "操作人用户 ID")
    private String operatorId;

    @Schema(description = "操作开始时间，UTC")
    private LocalDateTime operationTime;

    @Schema(description = "总耗时，毫秒")
    private Long durationMs;

    @Schema(description = "操作是否成功")
    private Boolean success;

    @Schema(description = "业务对象标识")
    private String businessId;

    @Schema(description = "阶段耗时报告")
    private String durationReport;

    @Schema(description = "HTTP 请求方法")
    private String httpMethod;

    @Schema(description = "MVC 路由模板")
    private String routePattern;

    @Schema(description = "业务返回码")
    private Integer resultCode;

    @Schema(description = "HTTP 状态码")
    private Integer httpStatusCode;

    @Schema(description = "异常类型全名")
    private String exceptionType;

    @Schema(description = "链路 ID")
    private String traceId;

    @Schema(description = "操作人的用户代码")
    private String operatorCode;

    @Schema(description = "操作人姓名")
    private String operatorName;
}
