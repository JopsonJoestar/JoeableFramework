package com.joeableframework.admin.modules.logging.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "sys_log")
@Schema(description = "系统操作日志")
public class SysLog extends CrudEntity {

    @TableId(value = "sys_log_id")
    @Schema(description = "操作日志主键")
    private String sysLogId;

    @TableField(value = "module_name")
    @Schema(description = "业务模块")
    private String moduleName;

    @TableField(value = "operation_name")
    @Schema(description = "操作名称")
    private String operationName;

    @TableField(value = "operator_id")
    @Schema(description = "操作人用户 ID")
    private String operatorId;

    @TableField(value = "operation_time")
    @Schema(description = "操作开始时间，UTC")
    private LocalDateTime operationTime;

    @TableField(value = "duration_ms")
    @Schema(description = "总耗时，毫秒")
    private Long durationMs;

    @TableField(value = "success")
    @Schema(description = "操作是否成功")
    private Boolean success;

    @TableField(value = "business_id")
    @Schema(description = "业务对象标识")
    private String businessId;

    @TableField(value = "duration_report")
    @Schema(description = "阶段耗时报告")
    private String durationReport;

    @TableField(value = "http_method")
    @Schema(description = "HTTP 请求方法")
    private String httpMethod;

    @TableField(value = "route_pattern")
    @Schema(description = "MVC 路由模板")
    private String routePattern;

    @TableField(value = "result_code")
    @Schema(description = "业务返回码")
    private Integer resultCode;

    @TableField(value = "http_status_code")
    @Schema(description = "HTTP 状态码")
    private Integer httpStatusCode;

    @TableField(value = "exception_type")
    @Schema(description = "异常类型全名")
    private String exceptionType;

    @TableField(value = "trace_id")
    @Schema(description = "链路 ID")
    private String traceId;
}
