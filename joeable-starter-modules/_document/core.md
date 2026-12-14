# Core 基础能力

`joeable-starter-core` 提供 Forest、XFile、dom4j、MapStruct 和 TransmittableThreadLocal。版本由 `joeable-dependencies` 管理。

## 标准响应

框架默认的 `R<T>` 使用 HTTP `200`。客户端只把数字 `code = 0` 视为成功。失败时读取 `message`，`data` 可携带字段错误或导入冲突明细。业务代码可直接返回 `R.fail(ResultCode.DUPLICATE_RECORD, "登录账号已存在")`。

[ResultCode](../joeable-starter-core/src/main/java/com/joeableframework/core/domain/result/ResultCode.java) 直接声明数字。四位码的千位表示分类，百位为 `0` 时对应 HTTP 语义，例如 410 对应 `4010`。百位为 `1–9` 时表示框架扩展码。标准语义见 [IANA 注册表](https://www.iana.org/assignments/http-status-codes/http-status-codes.xhtml) 和 [RFC 9110 第 15 节](https://www.rfc-editor.org/rfc/rfc9110.html#section-15)。

### 常用状态码选择

- 未登录或凭证失效使用 `UNAUTHENTICATED`，已登录但无操作权限使用 `FORBIDDEN`。找不到记录使用 `RESOURCE_NOT_FOUND`，确认资源已永久失效时使用 `RESOURCE_GONE`。
- 按旧版本更新未命中用 `VERSION_CONFLICT`，数据库锁竞争用 `CONCURRENT_MODIFICATION`。确实无法进一步区分的状态冲突使用 `RESOURCE_CONFLICT`。
- 资源导入校验失败使用 `IMPORT_VALIDATION_FAILED` 并返回 `data.items`。文件内容类型不支持用 `UNSUPPORTED_FILE_TYPE`，HTTP 请求媒体类型不支持用 `UNSUPPORTED_MEDIA_TYPE`。
- MVC 接收请求超时使用 `REQUEST_TIMEOUT`，异步处理超时按 Spring 的 503 使用 `SERVICE_UNAVAILABLE`，调用外部服务超时使用 `DEPENDENCY_TIMEOUT`。上传超限和限流分别对应 `CONTENT_TOO_LARGE` 和 `TOO_MANY_REQUESTS`。客户端收到限流提示后不自动重放写入请求。

| 场景 | 返回示例 |
| --- | --- |
| 业务键重复 | `R.fail(ResultCode.DUPLICATE_RECORD, "登录账号已存在")` |
| 乐观锁版本冲突 | `R.fail(ResultCode.VERSION_CONFLICT)` |
| 删除时仍有关联记录 | `R.fail(ResultCode.RELATED_DATA_EXISTS, "请先删除下级组织")` |
| 当前状态阻止操作 | `R.fail(ResultCode.INVALID_RESOURCE_STATE, "订单已发货，无法取消")` |
| 业务条件不满足 | `R.fail(ResultCode.BUSINESS_RULE_VIOLATION, "库存不足")` |

### 框架状态码表

常用编码以粗体标出。HTTP 一列给出原始语义，标准响应的实际 HTTP 状态仍为 `200`。

| 框架枚举 | code | HTTP | 默认提示 |
| --- | ---: | --- | --- |
| `SUCCESS` | **0** | 成功 | 调用成功 |
| `INVALID_ARGUMENT` | **4000** | 400 | 请求参数无效 |
| `UNAUTHENTICATED` | **4001** | 401 | 未登录或登录已失效 |
| `PAYMENT_REQUIRED` | 4002 | 402 | 需要支付 |
| `FORBIDDEN` | **4003** | 403 | 权限不足 |
| `RESOURCE_NOT_FOUND` | **4004** | 404 | 资源不存在 |
| `METHOD_NOT_ALLOWED` | **4005** | 405 | 请求方法不支持 |
| `NOT_ACCEPTABLE` | 4006 | 406 | 不支持请求的响应格式 |
| `PROXY_AUTHENTICATION_REQUIRED` | 4007 | 407 | 需要代理认证 |
| `REQUEST_TIMEOUT` | **4008** | 408 | 请求超时 |
| `RESOURCE_CONFLICT` | **4009** | 409 | 资源状态冲突 |
| `RESOURCE_GONE` | **4010** | 410 | 资源已失效 |
| `LENGTH_REQUIRED` | 4011 | 411 | 缺少请求内容长度 |
| `PRECONDITION_FAILED` | **4012** | 412 | 请求前置条件不满足 |
| `CONTENT_TOO_LARGE` | **4013** | 413 | 请求内容过大 |
| `URI_TOO_LONG` | 4014 | 414 | 请求地址过长 |
| `UNSUPPORTED_MEDIA_TYPE` | **4015** | 415 | 请求内容类型不支持 |
| `RANGE_NOT_SATISFIABLE` | 4016 | 416 | 请求范围无效 |
| `EXPECTATION_FAILED` | 4017 | 417 | 无法满足请求预期 |
| `MISDIRECTED_REQUEST` | 4021 | 421 | 请求发送至错误的服务器 |
| `BUSINESS_RULE_VIOLATION` | **4022** | 422 | 当前操作不符合业务规则 |
| `RESOURCE_LOCKED` | **4023** | 423 | 资源已锁定 |
| `FAILED_DEPENDENCY` | 4024 | 424 | 前置操作失败 |
| `TOO_EARLY` | 4025 | 425 | 请求提交过早 |
| `UPGRADE_REQUIRED` | 4026 | 426 | 需要升级通信协议 |
| `PRECONDITION_REQUIRED` | 4028 | 428 | 缺少请求前置条件 |
| `TOO_MANY_REQUESTS` | **4029** | 429 | 请求过于频繁，请稍后重试 |
| `REQUEST_HEADER_FIELDS_TOO_LARGE` | 4031 | 431 | 请求头过大 |
| `UNAVAILABLE_FOR_LEGAL_REASONS` | 4051 | 451 | 因法律原因无法提供该资源 |
| `REQUIRED_ARGUMENT_MISSING` | **4101** | 框架扩展 | 缺少必填参数 |
| `DUPLICATE_RECORD` | **4102** | 框架扩展 | 记录已存在 |
| `VERSION_CONFLICT` | **4103** | 框架扩展 | 数据已变化，请刷新后重试 |
| `RELATED_DATA_EXISTS` | **4104** | 框架扩展 | 存在关联数据，无法执行当前操作 |
| `INVALID_RESOURCE_STATE` | **4105** | 框架扩展 | 当前数据状态不允许此操作 |
| `RESOURCE_DISABLED` | 4106 | 框架扩展 | 资源已停用 |
| `RESOURCE_PROTECTED` | 4107 | 框架扩展 | 受保护的资源不允许此操作 |
| `DUPLICATE_SUBMISSION` | 4108 | 框架扩展 | 请勿重复提交 |
| `CONCURRENT_MODIFICATION` | **4109** | 框架扩展 | 数据正在被其他请求修改，请稍后重试 |
| `INVALID_HIERARCHY` | **4110** | 框架扩展 | 层级关系不合法 |
| `HIERARCHY_CYCLE` | 4111 | 框架扩展 | 层级关系不能形成循环 |
| `HIERARCHY_DEPTH_EXCEEDED` | 4112 | 框架扩展 | 层级深度已达上限 |
| `SEQUENCE_EXHAUSTED` | 4113 | 框架扩展 | 可用编号已耗尽 |
| `INVALID_REFERENCE` | **4114** | 框架扩展 | 关联数据无效 |
| `DUPLICATE_ITEM` | 4115 | 框架扩展 | 提交的数据存在重复项 |
| `IMMUTABLE_FIELD` | 4116 | 框架扩展 | 指定字段创建后不可修改 |
| `EMPTY_FILE` | 4120 | 框架扩展 | 文件内容为空 |
| `UNSUPPORTED_FILE_TYPE` | 4121 | 框架扩展 | 不支持该文件类型 |
| `FILE_CHECKSUM_MISMATCH` | 4122 | 框架扩展 | 文件完整性校验失败 |
| `UPLOAD_INCOMPLETE` | 4123 | 框架扩展 | 文件尚未上传完成 |
| `IMPORT_VALIDATION_FAILED` | **4124** | 框架扩展 | 导入数据校验失败 |
| `BATCH_SIZE_EXCEEDED` | 4130 | 框架扩展 | 批量操作数量超过限制 |
| `TASK_IN_PROGRESS` | 4131 | 框架扩展 | 任务正在执行中 |
| `TASK_NOT_READY` | 4132 | 框架扩展 | 任务尚未就绪 |
| `TASK_CANCELLED` | 4133 | 框架扩展 | 任务已取消 |
| `INTERNAL_ERROR` | **5000** | 500 | 系统处理失败 |
| `NOT_IMPLEMENTED` | 5001 | 501 | 暂不支持该功能 |
| `DEPENDENCY_ERROR` | **5002** | 502 | 依赖服务调用失败 |
| `SERVICE_UNAVAILABLE` | **5003** | 503 | 服务暂不可用 |
| `DEPENDENCY_TIMEOUT` | **5004** | 504 | 依赖服务调用超时 |
| `HTTP_VERSION_NOT_SUPPORTED` | 5005 | 505 | 不支持该 HTTP 版本 |
| `VARIANT_ALSO_NEGOTIATES` | 5006 | 506 | 服务器内容协商配置错误 |
| `INSUFFICIENT_STORAGE` | **5007** | 507 | 存储空间不足 |
| `LOOP_DETECTED` | 5008 | 508 | 检测到循环依赖 |
| `NETWORK_AUTHENTICATION_REQUIRED` | 5011 | 511 | 需要网络认证 |
| `DATA_WRITE_FAILED` | **5101** | 框架扩展 | 数据写入失败 |
| `DATA_READ_FAILED` | 5102 | 框架扩展 | 数据读取失败 |
| `DATA_INCONSISTENT` | 5103 | 框架扩展 | 数据一致性异常 |
| `CONFIGURATION_ERROR` | 5104 | 框架扩展 | 系统配置异常 |
| `FILE_STORAGE_ERROR` | 5105 | 框架扩展 | 文件存储失败 |
| `FILE_PROCESSING_FAILED` | 5106 | 框架扩展 | 文件处理失败 |
| `TASK_SUBMISSION_FAILED` | 5107 | 框架扩展 | 任务提交失败 |
| `TASK_EXECUTION_FAILED` | 5108 | 框架扩展 | 任务执行失败 |
| `INVALID_DEPENDENCY_RESPONSE` | 5109 | 框架扩展 | 依赖服务返回数据异常 |
| `UNKNOWN_ERROR` | **5199** | 框架扩展 | 系统异常，请稍后重试 |

HTTP 402 仅保留对应语义。未使用的 418、已废弃的 510 及未分配的状态不设专属枚举。MVC 对可以输出标准响应但未单独映射的 4xx、5xx 分别使用 `4000`、`5000`。

显式返回 `R.fail(ResultCode.NOT_ACCEPTABLE)` 可得到 `200 / 4006`。实际内容协商失败时保留 HTTP `406` 和空响应体。下载、流式响应、应用明确指定的特殊响应、已提交的响应以及容器或网关直接产生的错误沿用实际 HTTP 状态。

### 号段与使用边界

Core 统一维护 `ResultCode`。业务模块直接选择最能说明原因的枚举，使用 `message` 指明业务对象和可执行的处理方式。新增跨模块通用语义时在 Core 补充枚举、契约测试和上表。

| 号段 | 用途 |
| --- | --- |
| `0` | 唯一成功码 |
| `40xx`、`50xx` | 对应 HTTP 4xx、5xx 语义 |
| `4101–4109` | 必填参数、数据状态、重复及并发冲突 |
| `4110–4119` | 层级、关联及数据约束 |
| `4120–4129` | 文件及导入校验 |
| `4130–4139` | 批量操作及任务状态 |
| `4140–4999` | 业务扩展预留 |
| `5101–5109` | 系统处理及依赖故障 |
| `5110–5198`、`5200–5999` | 系统扩展预留 |
| `5199` | 未识别的系统异常 |

`1–999`、`1xxx–3xxx`、`6xxx–9xxx` 和未定义的编码均保留。只有表中已声明的失败枚举可以传给 `R.fail` 和 `BusinessException`。两个入口都拒绝 `SUCCESS`，省略提示时使用枚举的默认值。

在事务中已经写入部分数据，后续写入明确失败时，抛出 `new BusinessException(ResultCode.DATA_WRITE_FAILED, "保存角色授权失败")` 触发回滚。`getResultCode()` 返回枚举，`getCode()` 供操作日志读取数字。保留未识别异常的错误日志和 `5199` 响应。

### 升级注意事项

- 同步发布前后端。旧版 `4001` 表示依赖超时，新版表示未认证，超时改用 `5004`。客户端按新版 `code` 处理登录、授权和故障，禁止混用两套含义。
- Java 调用方统一改用 `ResultCode` 替代数字或模块枚举，并重新编译。Admin 已细分原 `4009` 等返回值，客户端需同步更新导入校验等分支。
- HTTP 访问日志中的 `200` 仅表示已返回标准响应。监控结合业务码与异常日志判断结果。历史 `sys_log.result_code` 保留原值，按发布时点区分版本。

## 业务枚举

独立业务枚举采用 `XxxEnum` 命名，实现 [IBaseEnum](../joeable-starter-core/src/main/java/com/joeableframework/core/enums/IBaseEnum.java)。`getCode()` 返回稳定的字符串编码，`getLabel()` 返回默认名称，`getColor()` 默认返回 `null`。业务判断使用枚举常量，展示配置不能改变编码含义。

需要同步为固定字典时，给枚举添加 [@SysDict](../joeable-starter-core/src/main/java/com/joeableframework/core/annotation/SysDict.java)，例如 `@SysDict(code = "SYS_ORG_TYPE", label = "组织类型")`。注解的编码标识整本字典，每个枚举项的编码标识一条明细。Core 只定义契约，发现和同步由 [Admin 数据字典](../../joeable-logical-modules/joeable-logical-admin/_document/sys-dict.md) 负责。

参考 [SysOrgTypeEnum](../../joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/common/enums/SysOrgTypeEnum.java)。数据库字段用 `@EnumValue` 映射原编码，JSON 用 `@JsonValue` 和带 `@JsonCreator` 的 `fromCode(Object)` 精确转换。未知值、数字序号和大小写不匹配均拒绝。登录状态、资源树及 `ResultCode` 继续使用各自的协议，不同步到字典。

## 参数校验

默认 [GlobalExceptionHandler](../joeable-starter-core/src/main/java/com/joeableframework/core/handler/GlobalExceptionHandler.java) 将 Spring MVC 的请求参数错误放在 `R.data.errors`。缺失必填的 `@RequestParam`、请求头或文件分段返回 `4101`。DTO 字段缺失、方法参数校验失败、类型转换失败和无法读取的 JSON 返回 `4000`。

```json
{
  "code": 4000,
  "message": "请求参数无效",
  "data": {
    "errors": [
      { "field": "sysUserCode", "message": "登录账号不能为空" },
      { "field": "sysUserPwd", "message": "密码至少需要8个字符" }
    ]
  }
}
```

- 每个字段保留一条提示。路径支持 `routeMeta.icon` 和 `extraOrgIds[1]`。表单级错误和无法定位到字段的请求体错误使用 `field: null`。
- JSON 反序列化失败时只返回能定位到的绑定错误，后续字段校验尚未执行。方法返回值校验失败按服务端错误处理。
- 跨字段规则可主动抛出 [InvalidArgumentException](../joeable-starter-core/src/main/java/com/joeableframework/core/exception/InvalidArgumentException.java)，例如 `throw new InvalidArgumentException(null, "不能同时提交两种筛选条件");`。能定位到字段时第一个参数传字段路径。主动异常和注解的固定提示会展示给客户端，禁止拼入请求原值、正则或底层异常。

## 服务暂不可用

Servlet 应用使用默认 [GlobalExceptionHandler](../joeable-starter-core/src/main/java/com/joeableframework/core/handler/GlobalExceptionHandler.java) 时，可在明确无法提供服务的操作边界抛出 [ServiceUnavailableException](../joeable-starter-core/src/main/java/com/joeableframework/core/exception/ServiceUnavailableException.java)。有原始异常时用带 `cause` 的构造器保留故障原因。处理器记录告警，响应为 HTTP `200`、业务码 `5003` 和固定提示「服务暂不可用」，附带 `Cache-Control: no-store`。内部异常信息仅用于诊断。

`BusinessException` 使用异常携带的枚举。Spring MVC 异常按原始状态匹配[框架状态码表](#框架状态码表)。未识别异常记录错误日志并返回 `5199`。默认异常处理器禁止缓存错误响应。

## Forest HTTP 客户端

用 `@ForestScan(basePackageClasses = CatalogClient.class)` 指定客户端接口所在的包，在 `forest.variables.catalogBaseUrl` 配置服务地址。注入客户端后即可调用远程接口，JSON 请求和响应复用应用的 Jackson 3 `JsonMapper`。应用可以声明自己的 `ForestJsonConverter` Bean，或用 `forest.converters.json.type` 指定转换器类。

```java
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;

import java.util.List;

public interface CatalogClient {

    @Post("${catalogBaseUrl}/products")
    List<ProductDto> listProducts(@JSONBody ProductQuery query);
}
```

## MapStruct 与 Lombok

用 `@Mapper(componentModel = "spring")` 声明可注入的 Mapper。继承 `joeable-starter-parent` 的应用会自动获得注解处理器配置。使用 Lombok 注解的应用需声明 `provided` 作用域的 `org.projectlombok:lombok`。

仅导入 `joeable-dependencies` BOM 的应用，在自己的构建中配置 Maven Compiler Plugin。以下处理器版本均由 BOM 提供。

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <version>3.14.1</version>
    <configuration>
        <release>21</release>
        <annotationProcessorPaths>
            <path>
                <groupId>org.projectlombok</groupId>
                <artifactId>lombok</artifactId>
            </path>
            <path>
                <groupId>org.projectlombok</groupId>
                <artifactId>lombok-mapstruct-binding</artifactId>
            </path>
            <path>
                <groupId>org.mapstruct</groupId>
                <artifactId>mapstruct-processor</artifactId>
            </path>
        </annotationProcessorPaths>
    </configuration>
</plugin>
```

## XML 与线程上下文

`SAXReader.createDefault()` 默认禁用外部实体和外部 DTD 的加载。

```java
import org.dom4j.io.SAXReader;

import java.io.StringReader;

var document = SAXReader.createDefault().read(new StringReader("<order id=\"1\"/>"));
String orderId = document.getRootElement().attributeValue("id");
```

对需要传播上下文的业务线程池使用 `TtlExecutors` 包装，线程池捕获任务提交时的值。

```java
import com.alibaba.ttl.TransmittableThreadLocal;
import com.alibaba.ttl.threadpool.TtlExecutors;

import java.util.concurrent.Executors;

var tenant = new TransmittableThreadLocal<String>();
try (var executor = TtlExecutors.getTtlExecutorService(Executors.newSingleThreadExecutor())) {
    tenant.set("tenant-a");
    try {
        String currentTenant = executor.submit(tenant::get).get();
    } finally {
        tenant.remove();
    }
}
```

## Arthas

需要诊断的应用显式添加 `com.taobao.arthas:arthas-spring-boot-starter`。Arthas 默认关闭，在本地诊断配置中设置 `spring.arthas.enabled=true` 即可启用。

## 上传文件

应用工作目录下的 `./uploads/public/` 用于公开文件，通过 `/uploads/**` 访问。`./uploads/private/` 用于私有附件，由业务应用鉴权后提供下载。

升级时，将已确认公开的历史文件按原相对路径复制到 `./uploads/public/`。例如，将 `./uploads/images/a.png` 复制到 `./uploads/public/images/a.png`，再访问原 URL `/uploads/images/a.png` 核对文件内容。

## 文件日志

依赖 Core 即可使用 Spring Boot 原生的 Logback 文件日志。默认以 `INFO` 输出到控制台和工作目录下的 `./logs/<应用名>.log`，应用名缺省时写入 `./logs/joeable.log`。日志按日及 `50MB` 分卷，归档压缩为 `.gz`，保留 14 个日周期。归档总量默认不限，应用可通过 `logging.logback.rollingpolicy.total-size-cap` 设置上限。

应用在业务处理、HTTP 调用和 MQ 消费等位置直接使用 SLF4J 记录日志。设置 `logging.file.name` 可指定文件。仅设置 `logging.file.path` 时，Spring Boot 在指定目录下写入 `spring.log`。Core 仅在两个文件属性都未配置时补默认文件名，显式空字符串也视为已配置。日志级别和滚动参数可通过 `logging.level` 和 `logging.logback.rollingpolicy` 覆盖。

Spring Boot 加载应用通过 `logging.config` 指定的文件，或按约定发现应用自带的 `logback-spring.xml`、`logback.xml`。应用有自己的 XML 时，根级别取自 `<root level>`，显式配置的 `logging.level.root` 可以覆盖它。使用原生配置时，可通过 `logging.structured.format.*` 启用结构化日志。需要纯控制台输出时，将 `logging.file.path` 设为空字符串，并保持 `logging.file.name` 为空或未配置。

应用可在 `src/main/resources/logback-spring.xml` 中引入 Joeable 的公共片段，并在根 logger 上选择输出目标。控制台和工程日志文件默认采用同一文本格式，包含毫秒时间、级别、应用名、线程、logger、消息及完整异常堆栈。可通过 `logging.pattern.*`、`logging.charset.*` 和 `logging.threshold.*` 调整格式、字符集和输出阈值。仅需控制台输出时，在根 logger 上只挂接 `CONSOLE`。

```xml
<configuration>
    <include resource="com/joeableframework/core/logging/logback-common.xml"/>
    <root level="WARN">
        <appender-ref ref="CONSOLE"/>
        <appender-ref ref="FILE"/>
    </root>
</configuration>
```

## HTTP 访问日志

访问日志记录实际 HTTP 状态。监控标准接口时，应结合 `R.code` 与异常日志识别失败。启用操作日志的接口可沿用 `SysLogAspect` 的业务成功判断。

使用内嵌 Tomcat 的 Core 应用默认在工作目录下生成 `./logs/<应用名>-access.<yyyy-MM-dd>.log`。应用名缺省时使用 `joeable`。访问日志由 Tomcat 按日滚动，保留 14 天。

每个请求记录一行，依次包含请求时间、来源 IP、HTTP 方法、请求路径、响应状态、毫秒耗时和响应字节数。默认格式通过 `%{joeable.accessLogPath}r` 记录请求路径。Servlet 过滤器去除各路径段的分号参数，保留实际路径。请求在进入过滤器前结束时，路径字段显示 `-`。可通过 `server.tomcat.accesslog.directory`、`server.tomcat.accesslog.pattern` 和 `server.tomcat.accesslog.max-days` 覆盖目录、格式和保留天数，设置 `server.tomcat.accesslog.enabled=false` 可关闭。 [Spring Boot 访问日志配置](https://docs.spring.io/spring-boot/how-to/webserver.html#howto.webserver.configure-access-logs)

## XFile 文件存储

业务应用继承 Starter Parent 或导入 Joeable BOM 后，加入 Core 即可注入 `FileStorageService`。从独立的 XFile Starter 升级时改用 Core 依赖，已引入 Core 的应用直接移除原来的独立 Starter 依赖。

```xml
<dependency>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-starter-core</artifactId>
</dependency>
```

默认平台为 `joeable-local-plus`，文件保存在应用工作目录的 `./uploads/private/`，默认关闭 HTTP 直连。业务应用授权后，可使用 `FileInfo` 流式下载或删除文件。

```java
import org.dromara.x.file.storage.core.FileInfo;

FileInfo uploaded = fileStorageService.of(file)
        .setObjectType("order")
        .setObjectId(orderId)
        .upload();
if (uploaded != null) {
    fileStorageService.download(uploaded).outputStream(outputStream);
    // 删除附件时调用 fileStorageService.delete(uploaded)。
}
```

默认使用上游 `DefaultFileRecorder`，应用可以在无数据源的情况下使用文件存储。业务负责目录校验、同名文件的覆盖策略、分片重传去重和记录持久化。业务可以声明自己的 `FileRecorder` Bean，接管上传、更新和删除回调，并支持 `getFileInfoByUrl(url)`、`download(url)` 和 `delete(url)`。 [上游文件记录接口](https://github.com/dromara/x-file-storage/blob/2.3.0/x-file-storage-core/src/main/java/org/dromara/x/file/storage/core/recorder/FileRecorder.java)

通过上游配置可以指定本地目录。显式配置 `local-plus` 时按整份列表替换默认配置。需要读取旧默认目录下的文件时，将下例的 `storage-path` 指向应用工作目录下 `./uploads/private/xfile/` 的绝对路径。

```yaml
dromara:
  x-file-storage:
    default-platform: joeable-local-plus
    local-plus:
      - platform: joeable-local-plus
        enable-storage: true
        enable-access: false
        domain: xfile://joeable-local-plus/
        storage-path: /data/joeable/uploads/
```

迁移时沿用原平台配置和存储目录。读取历史文件时，根据业务记录中的原平台标识、基础路径、相对路径和存储文件名恢复 `FileInfo`。切换对象存储时加入对应 SDK，并按上游配置注册平台。多实例部署使用各实例都能访问的共享文件目录或对象存储。 [上游快速入门](https://github.com/dromara/x-file-storage/blob/2.3.0/docs/%E5%BF%AB%E9%80%9F%E5%85%A5%E9%97%A8.md)

执行 `mvn -pl :joeable-starter-core -am verify` 可验证默认装配和本地文件操作。

## Core Java API 迁移

`PageQuery` 和 `PageResult` 移至 `com.joeableframework.core.domain.page`，`R` 和 `ResultCode` 移至 `com.joeableframework.core.domain.result`。将 `PageResult.items()` 和 `total()` 分别改为 `getItems()` 和 `getTotal()`。使用 `BusinessException(ResultCode)` 的代码也需更新 `ResultCode` 导入。更新后重新编译调用方。

`PageResult.getTotal()` 返回 `Long`，JSON 的 `total` 为整数。构造签名为 `PageResult(List<T>, long)`。传入的记录列表在构造时复制为只读列表，允许列表元素为 `null`。传入 `null` 列表时，`getItems()` 返回 `null`。使用旧版 `long getTotal()` 的 Java 调用方升级后需要重新编译。
