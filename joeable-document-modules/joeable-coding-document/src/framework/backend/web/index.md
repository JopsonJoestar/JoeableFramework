# Web 应用开发

`joeable-starter-web` 将 Spring MVC、请求参数绑定、异常处理和 Tomcat 访问日志接入应用。开发 REST 接口时，先约定请求的参数来源，再确定成功与失败的响应。

## 引入依赖

在[配置好依赖管理](../../getting-started/starter.md)的模块中引入 Web。

```xml
<dependency>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-starter-web</artifactId>
</dependency>
```

`RequestPathConstant`、`InvalidArgumentException`、MVC 异常处理和 Tomcat 访问日志由此模块提供。应用引入 Admin 时已包含 Web。操作日志需要单独的 [Logging](../logging/index.md) 及记录服务。

## 声明分页接口

下面的方法位于带有 `@RequestMapping("/rights/sys-user")` 的控制器中。查询参数从 URL 绑定，入口校验通过后再执行分页。

```java
@GetMapping(RequestPathConstant.PAGE)
@HasPermission("Admin:Rights:SysUser:Page")
public R<PageResult<SysUserRow>> doPageGrid(@Valid @ModelAttribute SysUserPageQuery query) {
    return R.ok(sysUserFacade.doPageGrid(query));
}
```

`@HasPermission` 来自 [Security](../security/index.md)，校验逻辑依赖应用提供的认证主体。JSON 写入参数使用 `@Valid @RequestBody`，单独的查询参数可使用 `@RequestParam`。

## 请求绑定与跨域

[WebMvcAutoConfiguration](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-starter-modules/joeable-starter-web/src/main/java/com/joeableframework/core/config/WebMvcAutoConfiguration.java) 在 Servlet MVC 应用中配置下列请求参数格式。应用可按类型覆盖，参数上的 `@DateTimeFormat` 优先。

| Java 类型 | 默认格式 | 应用配置 |
| --- | --- | --- |
| `LocalDate` | `yyyy-MM-dd` | `spring.mvc.format.date` |
| `LocalTime` | `HH:mm:ss` | `spring.mvc.format.time` |
| `LocalDateTime` | `yyyy-MM-dd HH:mm:ss` | `spring.mvc.format.date-time` |

JSON 请求体和响应的日期格式由 [Core 的 Jackson 配置](../core/json.md)控制。MVC 默认对 `/**` 允许所有跨域请求方法，不允许携带跨域凭证。控制器的跨域配置和应用的安全过滤链仍然适用。

## HTTP 响应

接口使用 [Core 标准响应](../core/index.md#标准响应)。应用已有 `GlobalExceptionHandler` Bean 时，默认异常处理器退让。认证和授权异常的处理见 [Security](../security/index.md)。

## 参数校验

默认 [GlobalExceptionHandler](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-starter-modules/joeable-starter-web/src/main/java/com/joeableframework/core/handler/GlobalExceptionHandler.java) 将 Spring MVC 的请求参数错误放在 `R.data.errors`。缺失必填的 `@RequestParam`、请求头或文件分段返回 `4101`。DTO 字段缺失、方法参数校验失败、类型转换失败和无法读取的 JSON 返回 `4000`。

```json
{
  "code": 4000,
  "message": "请求参数无效",
  "data": {
    "errors": [
      { "field": "sysUserCode", "message": "用户代码不能为空" },
      { "field": "sysUserPwd", "message": "密码至少需要8个字符" }
    ]
  }
}
```

- 每个字段保留一条提示。路径支持 `routeMeta.icon` 和 `extraOrgIds[1]`。表单级错误和无法定位到字段的请求体错误使用 `field: null`。
- JSON 反序列化失败时只返回能定位到的绑定错误，后续字段校验尚未执行。方法返回值校验失败按服务端错误处理。
- 跨字段规则可主动抛出 [InvalidArgumentException](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-starter-modules/joeable-starter-web/src/main/java/com/joeableframework/core/exception/InvalidArgumentException.java)，例如 `throw new InvalidArgumentException(null, "不能同时提交两种筛选条件");`。能定位到字段时第一个参数传字段路径。主动异常和注解的固定提示会展示给客户端，禁止拼入请求原值、正则或底层异常。

## 服务暂不可用

Servlet 应用使用默认 [GlobalExceptionHandler](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-starter-modules/joeable-starter-web/src/main/java/com/joeableframework/core/handler/GlobalExceptionHandler.java) 时，可在明确无法提供服务的操作边界抛出 [ServiceUnavailableException](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-starter-modules/joeable-starter-core/src/main/java/com/joeableframework/core/exception/ServiceUnavailableException.java)。有原始异常时用带 `cause` 的构造器保留故障原因。处理器记录告警，响应为 HTTP `200`、业务码 `5003` 和固定提示「服务暂不可用」，附带 `Cache-Control: no-store`。内部异常信息仅用于诊断。

`BusinessException` 使用异常携带的枚举。Spring MVC 异常按原始状态匹配[业务状态码表](../core/result-codes.md)。未识别异常记录错误日志并返回 `5199`。默认异常处理器禁止缓存错误响应。

## HTTP 访问日志

访问日志记录实际 HTTP 状态。监控标准接口时，应结合 `R.code` 与异常日志识别失败。启用操作日志的接口可沿用 `SysLogAspect` 的业务成功判断。

使用内嵌 Tomcat 的 Web 应用默认在工作目录下生成 `./logs/<应用名>-access.<yyyy-MM-dd>.log`。应用名缺省时使用 `joeable`。访问日志由 Tomcat 按日滚动，保留 14 天。

每个请求记录一行，依次包含请求时间、来源 IP、HTTP 方法、请求路径、响应状态、毫秒耗时和响应字节数。默认格式通过 `%{joeable.accessLogPath}r` 记录请求路径。Servlet 过滤器去除各路径段的分号参数，保留实际路径。请求在进入过滤器前结束时，路径字段显示 `-`。可通过 `server.tomcat.accesslog.directory`、`server.tomcat.accesslog.pattern` 和 `server.tomcat.accesslog.max-days` 覆盖目录、格式和保留天数，设置 `server.tomcat.accesslog.enabled=false` 可关闭。 [Spring Boot 访问日志配置](https://docs.spring.io/spring-boot/how-to/webserver.html#howto.webserver.configure-access-logs)

应用关闭访问日志或自定义日志格式时，默认请求路径过滤器退让。应用文件日志见 [Core 文件日志](../core/application-logs.md#文件日志)。

## 组合其他模块

- 引入 [`joeable-starter-logging`](../logging/index.md) 并提供 `ISysLogRecordService` 后，Servlet MVC 应用可使用 `@SysLog` 采集操作日志。
- 需要 `/uploads/**` 公开目录映射时，引入 [XFile](../xfile/index.md)。文件访问权限仍由应用决定。
- 自建认证的 Servlet 应用可按 [Security 接入说明](../security/index.md) 引入安全依赖，配置认证方式和 HTTP 过滤链。

## 验证请求

在有效会话下分别提交合法分页参数和缺少页码的请求。前者应返回列表与总数，后者应收到字段校验结果。对于流式下载，响应一旦提交就无法再转换为标准错误体。

在仓库根目录执行 `mvn -B -pl :joeable-starter-web -am test` 验证装配、MVC 请求、异常和访问日志行为。
