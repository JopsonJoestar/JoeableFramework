# 操作日志

排查一次请求时，先用操作时间、模块和结果定位记录，再用链路 ID 关联应用日志。`sys_log` 保存 [Logging](../../framework/backend/logging/index.md) 采集的业务事件，认证事件单独写入[登录日志](./sys-login-log.md)。

## 日志管理入口

超级管理员通过[资源管理](../rights/sys-res.md#json-导入)导入网页后台「日志管理」，再为角色分配「操作日志」菜单和「查看详情」按钮。超级管理员和获授权角色可查询全部有效日志，不按操作人、组织或文件归属限制。仅为需要全局排查权限的角色授权。

| 接口 | 权限码 | 返回内容 |
| --- | --- | --- |
| `GET /logging/sys-log/page` | `Admin:Logging:SysLog:Page` | `page` 从 1 开始，`pageSize` 控制每页条数。按操作时间、日志主键倒序，返回日志 ID、操作时间、模块、操作名称、操作人、结果及耗时。 |
| `GET /logging/sys-log/get-by-id` | `Admin:Logging:SysLog:GetById` | 按 `sysLogId` 获取详情，另含业务标识、结果码、HTTP 信息、异常类型、阶段报告和链路 ID。 |

分页和详情仅查询未删除的日志。日志查询本身不产生操作日志。权限不足返回 `4003`，找不到指定详情返回 `4004`。

| 筛选项 | 行为 |
| --- | --- |
| `moduleName`、`operationName` | 分别按模块和操作名称模糊匹配 |
| `success` | `false` 只查失败记录。省略时同时返回结果为空的历史记录 |
| `businessId`、`traceId` | 按业务标识和链路 ID 精确匹配 |
| `startTime`、`endTime` | 接收 UTC 的 `yyyy-MM-dd HH:mm:ss`，起始包含、结束不包含。可单独省略，两个边界同时提供时结束必须晚于起始 |

### 查询示例

查询某个 UTC 自然日的操作时，结束时间取次日零点。这样相邻两天的查询不会重复统计边界记录。

```http
GET /logging/sys-log/page?page=1&pageSize=20&startTime=2026-01-01%2000:00:00&endTime=2026-01-02%2000:00:00
```

## 操作人展示

分页的筛选、计数和排序只访问 `sys_log`。操作人仅用于展示，用户删除后保留日志上的操作人 ID。Facade 对本页操作人执行至多一次展示信息批量查询，详情通过 `getOptById` 获取日志，再通过 [Spring Cache](../../ecwms/configuration/index.md#用户展示缓存) 读取单个操作人。

`SysLogConvert` 的列表行与详情均通过 `@Context AdminNameContext` 复用同一份用户信息。账号和姓名映射使用 [rights 的名称转换](../rights/sys-rights.md#名称展示和查询)。以下两个字段共享一次查询，用户停用后仍可显示，查不到用户时两项均为空。

```java
@Mapping(target = "operatorName", source = "operatorId", qualifiedBy = SysUserName.class)
@Mapping(target = "operatorCode", source = "operatorId", qualifiedBy = SysUserCode.class)
SysLogDetail toDetail(SysLog log, @Context AdminNameContext context);
```

## 记录映射

单条日志记录模块、操作名称、业务对象标识、操作人和链路 ID。排查耗时或业务失败时，重点检查以下字段。

| 字段 | 说明 |
| --- | --- |
| `operation_time`、`create_time` | UTC 操作开始时间和日志创建时间，异步写入时两者可能不同 |
| `duration_ms`、`duration_report` | 总耗时以毫秒计。阶段耗时原样保留多行文本，未标记阶段时为空 |
| `success`、`result_code` | 操作是否成功，以及记录中可用的业务结果码 |
| `http_status_code`、`exception_type` | HTTP 状态和异常类全名，只有采集到相应信息时才写入 |

## HTTP 与后台任务

| 场景 | 字段映射 |
| --- | --- |
| HTTP 操作 | [Logging](../../framework/backend/logging/index.md#mvc-自动采集) 的 `@SysLog` 切面采集的请求方法写入 `http_method`，路由模板写入 `route_pattern`，例如 `PUT` 和 `/roles/{roleId}`。HTTP 状态可读取时写入 `http_status_code` |
| 后台任务 | 通过 `SysLogRecorder` 提交操作名称、UTC 开始时间、耗时和执行结果。没有 HTTP 上下文时，`http_method`、`route_pattern` 和 `http_status_code` 留空 |

## 异步写入与诊断

Admin 注册 `SysLogRecordService`，由 Logging 的 `joeableSysLogExecutor` 异步调用，保存业务执行时采集的操作人。登录审计使用独立的 `sysLoginLogExecutor`。队列满、写库失败或进程退出时可能丢失记录。排查缺失记录时查看 `SysLogRecorder` 的拒绝或写入失败告警，原业务响应不受影响。记录稍后可见，可刷新查询。

`TraceIdFilter` 保留 MDC 已有的 `traceId`，缺失时为请求生成 32 位无连字符 UUID，请求结束后恢复原值。后台任务按提交的记录保存。只有调用方提供了业务标识或阶段计时才会显示相应内容，不解析请求正文或响应正文，不采集密码、令牌。登录、访问日志和运行日志不在本页采集范围内。

[查询接口](https://github.com/JopsonJoestar/JoeableFramework/tree/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/api/logging/sys-log)按 UTC 接收时间范围。列表按当前时区展示，详情按需加载，可复制已有的链路 ID，查看 HTTP 信息、异常类型和阶段耗时。操作日志异步写入，刚完成的操作可稍后刷新查看。

需要接入其他存储时，参见[操作日志持久化示例](../../framework/backend/logging/persistence.md#操作日志持久化示例)。
