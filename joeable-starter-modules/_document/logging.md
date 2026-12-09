# 操作日志

业务应用实现并注册 `ISysLogRecordService` Bean 后，Core 自动启用操作日志。同步 MVC Controller 方法可标注 `@SysLog(value = "修改角色", module = "权限")`。框架从 `LoginUserIdProvider` 取得操作人，采集请求方法、路由模板和链路 ID，并根据方法抛出的异常、`R` 业务码或可读取的 HTTP 状态判断结果。

`@SysLog` 的操作名称必填。注解名称为空或仅含空白时，框架发出告警并跳过该条日志，Controller 照常执行。

在 `@SysLog` 方法的同步业务调用内，用 `SysLogTimer.stage(...)` 标记需要计时的阶段。退出代码块时停止计时，重叠的内层标记沿用外层阶段。

```java
try (var stage = SysLogTimer.stage("保存订单")) {
    orderService.save(order);
}
```

`duration_ms` 记录整个业务方法的总耗时。`duration_report` 原样保存 `StopWatch.prettyPrint(TimeUnit.MILLISECONDS)` 返回的多行文本，其中的合计是已标记阶段的累计耗时。未标记阶段时，报表字段为空。

后台任务开始时用 `LocalDateTime.now(ZoneOffset.UTC)` 取得 UTC 开始时间。业务结果确定后，通过注入的 `SysLogRecorder` 显式提交开始时间、耗时和成功标记。

```java
sysLogRecorder.record(SysLogRecord.builder()
        .moduleName("订单")
        .operationName("订单归档")
        .businessId("ORD-1001")
        .operationTime(operationStartedAtUtc)
        .durationMs(durationMs)
        .success(true)
        .build());
```

`record` 内部向专用执行器提交记录，由一个守护线程调用 `ISysLogRecordService.save`。队列容量为 1024，同类拒绝或写入告警每分钟最多一条。容器关闭时最多等待执行器排空 5 秒，之后日志线程可随 JVM 退出。队列满、写入失败或退出时尚未写完的记录可能丢失，业务调用照常结束。

业务应用负责表结构和持久化实现。参照 X File Storage 的记录器接入方式，可使用下文的 MyBatis-Plus 示例。 [X File Storage 保存上传记录](https://github.com/dromara/x-file-storage/blob/2.3.0/docs/%E5%9F%BA%E7%A1%80%E5%8A%9F%E8%83%BD.md#保存上传记录) · [操作日志持久化示例](#操作日志持久化示例)

## 操作日志持久化示例

在业务应用的 MySQL 库中创建 `sys_log`。应用负责日志的查询权限和归档策略。 [MyBatis-Plus 接入](mybatisplus.md)

```sql
CREATE TABLE sys_log (
    sys_log_id CHAR(32) NOT NULL COMMENT '操作日志主键',
    module_name VARCHAR(64) NULL COMMENT '业务模块名称',
    operation_name VARCHAR(128) NULL COMMENT '操作名称',
    business_id VARCHAR(128) NULL COMMENT '业务对象标识',
    operator_id CHAR(32) NULL COMMENT '操作人主键',
    operation_time DATETIME(3) NULL COMMENT '操作开始时间，UTC',
    duration_ms BIGINT NULL COMMENT '业务执行耗时，毫秒',
    duration_report TEXT NULL COMMENT '业务阶段耗时报表',
    http_method VARCHAR(16) NULL COMMENT 'HTTP 请求方法',
    route_pattern VARCHAR(512) NULL COMMENT 'MVC 路由模板',
    success BIT(1) NULL COMMENT '1 成功，0 失败',
    result_code INT NULL COMMENT '业务返回码',
    http_status_code SMALLINT UNSIGNED NULL COMMENT 'HTTP 状态码',
    exception_type VARCHAR(255) NULL COMMENT '异常类全名',
    trace_id VARCHAR(64) NULL COMMENT '链路追踪标识',
    create_id CHAR(32) NULL COMMENT '创建人主键',
    create_time DATETIME(3) NULL COMMENT '记录创建时间',
    update_id CHAR(32) NULL COMMENT '最近更新人主键',
    update_time DATETIME(3) NULL COMMENT '最近更新时间',
    version BIGINT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted BIT(1) NULL DEFAULT b'0' COMMENT '0 有效，1 已删除',
    PRIMARY KEY (sys_log_id),
    KEY idx_sys_log_deleted_operation_time (deleted, operation_time, sys_log_id),
    KEY idx_sys_log_operator_id_deleted_operation_time
        (operator_id, deleted, operation_time, sys_log_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统操作日志';
```

已有 `sys_log` 表缺少 `duration_report` 时，执行以下增量 SQL。历史行的报表字段为空。

```sql
ALTER TABLE sys_log
    ADD COLUMN duration_report TEXT NULL COMMENT '业务阶段耗时报表' AFTER duration_ms;
```

若需放宽旧表的可空性，先用 `SHOW CREATE TABLE sys_log` 核对实际定义，再通过独立迁移用 `MODIFY COLUMN` 调整相应列，沿用原类型、默认值和注释。

将下面的类型放到应用的组件和 Mapper 扫描范围内。操作名称、开始时间、耗时和成功标记在构造记录时校验。工作线程使用记录中的操作人 ID 设置创建人。现有 `AuditMetaObjectHandler` 填充创建和更新时间，版本与逻辑删除标志使用数据库默认值。列表通过 MyBatis-Plus 查询有效记录，时间筛选参数使用 UTC。

```java
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.logging.ISysLogRecordService;
import com.joeableframework.core.logging.SysLogRecord;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import com.joeableframework.mybatisplus.mapper.BaseMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Getter
@Setter
@Schema(description = "系统操作日志")
@TableName(value = "sys_log")
class SysLogEntity extends CrudEntity {
    @Schema(description = "操作日志主键")
    @TableId(value = "sys_log_id", type = IdType.ASSIGN_UUID)
    private String sysLogId;

    @Schema(description = "业务模块名称")
    @TableField(value = "module_name")
    private String moduleName;

    @Schema(description = "操作名称")
    @TableField(value = "operation_name")
    private String operationName;

    @Schema(description = "业务对象标识")
    @TableField(value = "business_id")
    private String businessId;

    @Schema(description = "操作人主键")
    @TableField(value = "operator_id")
    private String operatorId;

    @Schema(description = "操作开始时间，UTC")
    @TableField(value = "operation_time")
    private LocalDateTime operationTime;

    @Schema(description = "业务执行耗时，毫秒")
    @TableField(value = "duration_ms")
    private Long durationMs;

    @Schema(description = "业务阶段耗时报表")
    @TableField(value = "duration_report")
    private String durationReport;

    @Schema(description = "HTTP 请求方法")
    @TableField(value = "http_method")
    private String httpMethod;

    @Schema(description = "MVC 路由模板")
    @TableField(value = "route_pattern")
    private String routePattern;

    @Schema(description = "操作是否成功")
    @TableField(value = "success")
    private Boolean success;

    @Schema(description = "业务返回码")
    @TableField(value = "result_code")
    private Integer businessResultCode;

    @Schema(description = "HTTP 状态码")
    @TableField(value = "http_status_code")
    private Integer httpStatusCode;

    @Schema(description = "异常类全名")
    @TableField(value = "exception_type")
    private String exceptionType;

    @Schema(description = "链路追踪标识")
    @TableField(value = "trace_id")
    private String traceId;
}

@Mapper
interface SysLogMapper extends BaseMapper<SysLogEntity> {
}

@Service
@RequiredArgsConstructor
class SysLogRecordService implements ISysLogRecordService {
    private final SysLogMapper mapper;

    @Override
    public void save(SysLogRecord record) {
        SysLogEntity entity = new SysLogEntity();
        entity.setModuleName(record.getModuleName());
        entity.setOperationName(record.getOperationName());
        entity.setBusinessId(record.getBusinessId());
        entity.setOperatorId(record.getOperatorId());
        entity.setCreateId(record.getOperatorId());
        entity.setOperationTime(record.getOperationTime().truncatedTo(ChronoUnit.MILLIS));
        entity.setDurationMs(record.getDurationMs());
        entity.setDurationReport(record.getDurationReport());
        entity.setHttpMethod(record.getHttpMethod());
        entity.setRoutePattern(record.getRoutePattern());
        entity.setSuccess(record.getSuccess());
        entity.setBusinessResultCode(record.getBusinessResultCode());
        entity.setHttpStatusCode(record.getHttpStatusCode());
        entity.setExceptionType(record.getExceptionType());
        entity.setTraceId(record.getTraceId());
        if (mapper.insert(entity) != 1) {
            throw new IllegalStateException("操作日志写入失败");
        }
    }

    public Page<SysLogEntity> page(Page<SysLogEntity> page, LocalDateTime from, LocalDateTime to,
            String operatorId, String moduleName, Boolean success) {
        var query = Wrappers.<SysLogEntity>lambdaQuery()
                .ge(from != null, SysLogEntity::getOperationTime, from)
                .lt(to != null, SysLogEntity::getOperationTime, to)
                .eq(operatorId != null, SysLogEntity::getOperatorId, operatorId)
                .eq(moduleName != null, SysLogEntity::getModuleName, moduleName)
                .eq(success != null, SysLogEntity::getSuccess, success)
                .orderByDesc(SysLogEntity::getOperationTime, SysLogEntity::getSysLogId);
        return mapper.selectPage(page, query);
    }
}
```
