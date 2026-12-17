# 依赖管理与模块接入

接入外部应用分两步。先在 JoeableFramework 仓库中安装所需构件，再到应用的 POM 中选择 Parent 或 BOM，并声明要使用的 Starter。

## 从源码安装

在仓库根目录安装 Web 及其依赖。

```powershell
mvn -B -pl :joeable-starter-web -am install
```

检查构建摘要中的 `joeable-dependencies`、`joeable-starter-parent`、`joeable-starter-core` 和 `joeable-starter-web`。使用多个 Starter 时，给 `-pl` 传入逗号分隔的构件列表，例如 `-pl ':joeable-starter-web,:joeable-starter-cache'`。仅执行 `verify` 不会将构件安装到本地仓库。

独立应用需要与安装命令使用同一个 Maven 本地仓库。要保留本机已有的同版本构件，可以在两个工程的 Maven 命令中都指定 `"-Dmaven.repo.local=$repo"`，其中 `$repo` 为同一个专用目录的绝对路径。首次使用空目录时还需下载第三方依赖和构建插件。

## 管理版本

### 继承 Starter Parent

适用于可以选择父工程的应用。在 `pom.xml` 的项目坐标之前声明父工程，继承 Java 21 编译设置、注解处理器和依赖版本。

```xml
<parent>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-starter-parent</artifactId>
    <version>1.0.0</version>
    <relativePath/>
</parent>
```

`<relativePath/>` 让外部工程按坐标解析 Parent，避免误用上级目录中的 POM。

### 导入 BOM

应用已有父工程时，把以下依赖放进项目的 `dependencyManagement`。BOM 负责版本管理，构建插件由项目配置。

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>com.joeableframework</groupId>
            <artifactId>joeable-dependencies</artifactId>
            <version>1.0.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

## 选择模块

在 `dependencies` 中声明需要的 Starter，例如开发 MVC 接口时使用以下依赖。

```xml
<dependency>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-starter-web</artifactId>
</dependency>
```

下面的箭头表示左侧模块会引入右侧的 Joeable 模块。各模块的完整坐标见[模块清单](../introduction/index.md#模块与文档)。

```text
Web ─────────────────────────────────► Core
Logging ─────────────────────────────► Core
Data Scope ──┬─► MyBatis-Plus ───────► Core
             └─► Security ───────────► Core
```

| 需要的能力 | 还要准备什么 |
| --- | --- |
| MVC 访问日志与异常响应 | Web 提供 Servlet MVC。业务操作采集另选 [Logging](../backend/logging/index.md) 并提供记录服务 |
| Servlet 认证 | [Security](../backend/security/index.md)、Web 和 `spring-boot-starter-security`。引入 Admin 时可使用其默认认证 |
| 数据访问 | [MyBatis-Plus](../backend/mybatis-plus/index.md) 以及应用的数据库驱动与数据源 |
| 按登录身份限制查询 | [Data Scope](../backend/data-scope/index.md) 和应用提供的范围解析器 |
| Redis 缓存与分布式锁 | [Cache](../backend/cache/index.md) 按功能配合 Redis 客户端与 Lock4j |
| 独立文件存储或远程请求 | 按需引入 [XFile](../backend/xfile/index.md) 或 [Forest](../backend/forest/index.md) |

仅需要切面时可以直接声明 `spring-boot-starter-aspectj`。

## 在独立应用中验证

在框架源码目录之外运行 `mvn -B clean verify`。用 `mvn dependency:tree` 确认应用声明的 Web 引入了 Core。启动应用上下文，在 MVC 应用中检查异常处理器是否装配。仅验证编译无法发现条件配置缺失。

如果 Maven 提示某个 Starter 未指定版本，检查生效的 Parent 或 BOM 是否包含该构件。相同的 `1.0.0` 坐标可能对应不同时间安装的源码。核对安装目录、消费目录及所选模块后，从同一份源码重新安装所需构件。

## 自动装配如何生效

```text
应用声明 Starter
    ↓
Spring Boot 读取 AutoConfiguration.imports
    ↓
检查类路径、应用类型、配置属性及已有 Bean
    ├── 满足装配条件 → 注册对应组件
    └── 条件不满足   → 检查条件报告和应用自定义实现
```

仅引入第三方 SDK 不能加载 Joeable 的自动配置。以日志为例，提供 `ISysLogRecordService` 后才能获得日志记录器，MVC 自动采集还依赖 Servlet 环境。可在本地启动时使用 `--debug` 查看条件评估报告。

## 构建期工具

### MapStruct 与 Lombok

在使用转换器的模块声明 `org.mapstruct:mapstruct`。用 `@Mapper(componentModel = "spring")` 声明可注入的 Mapper。继承 `joeable-starter-parent` 的应用会自动获得注解处理器配置。使用 Lombok 注解的应用需声明 `provided` 作用域的 `org.projectlombok:lombok`。

如果仅导入 `joeable-dependencies` BOM 的应用，在自己的构建中配置 Maven Compiler Plugin。以下处理器版本均由 BOM 提供。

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

## 可选工具

### 读取 XML

使用 XML 解析时先声明 `org.dom4j:dom4j`。`SAXReader.createDefault()` 默认禁用外部实体和外部 DTD 的加载。

```java
import org.dom4j.io.SAXReader;

import java.io.StringReader;

var document = SAXReader.createDefault().read(new StringReader("<order id=\"1\"/>"));
String orderId = document.getRootElement().attributeValue("id");
```

### 在任务间传递上下文

按需声明 `com.alibaba:transmittable-thread-local`。对需要传播上下文的业务线程池使用 `TtlExecutors` 包装，线程池捕获任务提交时的值。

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
