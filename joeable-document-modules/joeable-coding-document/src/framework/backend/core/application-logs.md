# 应用日志与运行诊断

排查一次请求时，先区分进程运行、HTTP 访问和业务执行三个观察点。

| 需要确认 | 查看位置 |
| --- | --- |
| 进程启动、依赖连接、异常堆栈 | 本文的应用文件日志 |
| 请求是否到达 Tomcat、返回何种 HTTP 状态 | [HTTP 访问日志](../web/index.md#http-访问日志) |
| 哪个操作失败、耗时在哪个阶段 | [操作日志采集](../logging/index.md) |

## 文件日志

Core 使用 Spring Boot 的 `spring-boot-starter-logging` 提供的 Logback 日志实现。默认以 `INFO` 输出到控制台和工作目录下的 `./logs/<应用名>.log`，应用名缺省时写入 `./logs/joeable.log`。日志按日及 `50MB` 分卷，归档压缩为 `.gz`，保留 14 个日周期。归档总量默认不限，应用可通过 `logging.logback.rollingpolicy.total-size-cap` 设置上限。

### 指定输出位置

在应用的配置文件中可以同时设置日志文件和滚动上限。

```yaml
logging:
  file:
    name: ./logs/service.log
  logback:
    rollingpolicy:
      total-size-cap: 2GB
```

应用在业务处理、HTTP 调用和 MQ 消费等位置直接使用 SLF4J 记录日志。设置 `logging.file.name` 可指定文件。仅设置 `logging.file.path` 时，Spring Boot 在指定目录下写入 `spring.log`。Core 仅在两个文件属性都未配置时补默认文件名，显式空字符串也视为已配置。日志级别和滚动参数可通过 `logging.level` 和 `logging.logback.rollingpolicy` 覆盖。

### 自定义格式与输出目标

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

## 本地运行诊断

需要诊断的应用显式添加 `com.taobao.arthas:arthas-spring-boot-starter`。Arthas 默认关闭，在本地诊断配置中设置 `spring.arthas.enabled=true` 即可启用。

## 为什么没有看到日志文件

先确认进程的工作目录和应用名。如果设置了 `logging.file.name` 或 `logging.file.path`，按指定位置查找。使用自定义 Logback 配置时，核对根 logger 是否引用了文件输出目标。容器部署还要检查[日志卷](../../../ecwms/deployment/docker.md#服务组成)的挂载位置。
