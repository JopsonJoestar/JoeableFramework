# 操作日志采集

操作日志用来回答谁在何时执行了什么操作、执行结果如何、耗时多少。同步 MVC 请求可以用注解采集。后台任务可在结果确定后主动提交一条记录。

## 接入方式

继承 Starter Parent 或导入 Joeable BOM 后，在使用操作日志的模块中声明以下依赖。

```xml
<dependency>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-starter-logging</artifactId>
</dependency>
```

Logging 引入 [Core](../core/index.md) 和 AspectJ。应用提供一个 `ISysLogRecordService` Bean 实现持久化，框架据此创建 `SysLogRecorder` 和专用异步执行器。未提供记录服务时，记录器、执行器和切面均不会创建。

记录服务可由应用的 `@Service` 或 `@Bean` 提供。若业务模块通过自动配置注册记录服务，使用 `@AutoConfiguration(before = SysLogAutoConfiguration.class)` 确保记录服务先注册。可参考 [Admin 自动配置](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/common/config/AdminAutoConfiguration.java)。

| 应用环境 | 配合 Logging 使用的依赖 | 有记录服务时的行为 |
| --- | --- | --- |
| 后台任务 | 无需 Web 依赖 | 通过 `SysLogRecorder` 手动提交 |
| 仅 Servlet | 应用已有的 Servlet 依赖 | 仅手动提交 |
| 原生 Spring Boot MVC | 应用已有的 `spring-boot-starter-webmvc` | 手动提交及 `@SysLog` 自动采集，保留应用自己的 MVC 异常处理和访问日志配置 |
| Joeable MVC | [`joeable-starter-web`](../web/index.md) | 手动提交及 `@SysLog` 自动采集，沿用 Joeable 的 MVC 配置 |
| Logical Admin | Admin 已声明 Logging 和 Web | 通过 [SysLogRecordService](../../../admin/logging/sys-log.md) 写入 `sys_log` |

文件日志和 HTTP 访问日志分别由 [Core](../core/application-logs.md) 与 [Web](../web/index.md#http-访问日志) 配置。Spring Boot 的基础日志组件负责常规应用日志，采集业务事件还需提供[操作记录服务](./persistence.md)。

## MVC 自动采集

在启用 Spring AOP 的 Servlet MVC 应用中，`SysLogWebAutoConfiguration` 等待记录服务和记录器就绪后创建 `SysLogAspect`。以下是角色控制器类级路径 `/rights/sys-role` 下的编辑方法。

```java
@PostMapping(RequestPathConstant.UPDATE_BY_ID)
@HasPermission("Admin:Rights:SysRole:UpdateById")
@SysLog(value = "修改角色", module = "系统角色")
public R<String> doUpdateById(@Valid @RequestBody SysRoleUpdateParam param) {
    return sysRoleFacade.doUpdateById(param);
}
```

切面在请求线程采集操作人、请求方法、路由模板和链路 ID，根据方法抛出的异常、`R` 业务码或可读取的 HTTP 状态判断结果。缺少 `LoginUserIdProvider` 或获取操作人失败时，操作人留空。链路 ID 取自当前 MDC 的 `traceId`。记录快照不保存原始请求参数。

`@SysLog` 的操作名称必填。注解名称为空或仅含空白时，框架发出告警并跳过该条日志，Controller 照常执行。

## 分阶段计时

在 `@SysLog` 方法的同步业务调用内，用 `SysLogTimer.stage(...)` 标记需要计时的阶段。退出代码块时停止计时，重叠的内层标记沿用外层阶段。

```java
try (var stage = SysLogTimer.stage("保存订单")) {
    orderService.save(order);
}
```

`duration_ms` 记录整个业务方法的总耗时。`duration_report` 原样保存 `StopWatch.prettyPrint(TimeUnit.MILLISECONDS)` 返回的多行文本，其中的合计是已标记阶段的累计耗时。未标记阶段时，报表字段为空。

## 手动记录与异步写入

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

### 从提交到写入

```text
业务请求或后台任务
    └─ 生成不可变记录 → 提交到有界队列 → 工作线程调用 save → 应用存储
```

`record` 向 `joeableSysLogExecutor` 提交不可变快照，由一个守护线程调用 `ISysLogRecordService.save`。应用的实现应在该线程同步保存快照，操作人和链路 ID 从记录中读取。队列容量为 1024，同类拒绝或写入告警每分钟最多一条。容器关闭时最多等待执行器排空 5 秒，之后日志线程可随 JVM 退出。队列满、写入失败或退出时尚未写完的记录可能丢失，业务调用照常结束。

如果收到了正常的业务响应却查不到记录，请先排查注解是否生效、记录服务是否注册以及队列是否告警。持久化和查询处理见[日志持久化与扩展](./persistence.md)。
