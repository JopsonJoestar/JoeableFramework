# 系统操作日志业务规则

`sys_log` 承接应用经 `ISysLogRecordService` 保存的 `SysLogRecord`。字段与查询索引沿用 Core 的操作日志建表示例。 [Admin 建表 SQL](../_database/joeable-admin-schema.sql) · [Core 操作日志](../../../joeable-starter-modules/_document/logging.md#操作日志持久化示例)

## 记录映射

- 保存模块、操作名称、业务对象标识、操作人和链路 ID。`operation_time` 记录 UTC 操作开始时间，`create_time` 记录日志创建时间。
- `duration_ms` 记录操作总耗时，单位为毫秒。`duration_report` 原样保存阶段耗时的多行文本，未标记阶段时留空。
- `success` 记录操作结果。记录中有业务结果码、HTTP 状态码或异常类全名时，分别写入 `result_code`、`http_status_code` 和 `exception_type`。

## HTTP 与后台任务

| 场景 | 字段映射 |
| --- | --- |
| HTTP 操作 | `@SysLog` 采集的请求方法写入 `http_method`，路由模板写入 `route_pattern`，例如 `PUT` 和 `/roles/{roleId}`。HTTP 状态可读取时写入 `http_status_code` |
| 后台任务 | 通过 `SysLogRecorder` 提交操作名称、UTC 开始时间、耗时和执行结果。没有 HTTP 上下文时，`http_method`、`route_pattern` 和 `http_status_code` 留空 |

查询未删除的日志记录时，按 UTC 操作时间筛选，可同时指定 `operator_id`。
