# Core 基础能力

`joeable-starter-core` 提供 Forest、XFile、dom4j、MapStruct 和 TransmittableThreadLocal。版本由 `joeable-dependencies` 管理。

## 参数校验

默认 [GlobalExceptionHandler](../joeable-starter-core/src/main/java/com/joeableframework/core/handler/GlobalExceptionHandler.java) 将 Spring MVC 的请求参数错误放在 `R.data.errors`。缺失必填的 `@RequestParam`、请求头或文件分段返回 `400 / 1001`。DTO 字段缺失、方法参数校验失败、类型转换失败和无法读取的 JSON 返回 `400 / 1000`。

```json
{
  "code": 1000,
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

Servlet 应用使用默认 [GlobalExceptionHandler](../joeable-starter-core/src/main/java/com/joeableframework/core/handler/GlobalExceptionHandler.java) 时，可在明确无法提供服务的操作边界抛出 [ServiceUnavailableException](../joeable-starter-core/src/main/java/com/joeableframework/core/exception/ServiceUnavailableException.java)。有原始异常时用带 `cause` 的构造器保留故障原因。处理器记录告警，响应为 HTTP `503`、业务码 `5001` 和固定提示「服务暂不可用」，附带 `Cache-Control: no-store`。内部异常信息仅用于诊断。

仅显式抛出的该异常使用上述映射。`BusinessException` 保持 HTTP `200` 和指定业务码，Spring MVC 按状态处理的其他 5xx 异常保留原 HTTP 状态和业务码 `5000`，未识别异常返回 `500 / 9000`。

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
