# JoeableFramework

Joeable 是一套基于 Spring Boot 的 Java 业务系统开发框架，旨在用精简的工程结构降低新项目的搭建成本。它将通用后台能力封装为可复用的 Starter，让多个 Web 应用共享同一套基础能力，并各自扩展业务逻辑、管理配置和独立部署。

## Core 基础能力

`joeable-starter-core` 提供 Forest、XFile、dom4j、MapStruct 和 TransmittableThreadLocal。版本由 `joeable-dependencies` 管理。

### Forest HTTP 客户端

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

### MapStruct 与 Lombok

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

### XML 与线程上下文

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

### Arthas

需要诊断的应用显式添加 `com.taobao.arthas:arthas-spring-boot-starter`。Arthas 默认关闭，在本地诊断配置中设置 `spring.arthas.enabled=true` 即可启用。

### 上传文件

应用工作目录下的 `./uploads/public/` 用于公开文件，通过 `/uploads/**` 访问。`./uploads/private/` 用于私有附件，由业务应用鉴权后提供下载。

升级时，将已确认公开的历史文件按原相对路径复制到 `./uploads/public/`。例如，将 `./uploads/images/a.png` 复制到 `./uploads/public/images/a.png`，再访问原 URL `/uploads/images/a.png` 核对文件内容。

### 文件日志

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

### XFile 文件存储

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

### Core Java API 迁移

`PageQuery` 和 `PageResult` 移至 `com.joeableframework.core.domain.page`，`R` 和 `ResultCode` 移至 `com.joeableframework.core.domain.result`。将 `PageResult.items()` 和 `total()` 分别改为 `getItems()` 和 `getTotal()`。使用 `BusinessException(ResultCode)` 的代码也需更新 `ResultCode` 导入。更新后重新编译调用方。

## MyBatis-Plus 数据库 Starter

业务应用继承 Starter Parent 或导入 Joeable BOM 后，添加以下依赖。MySQL 驱动由应用选择。MyBatis-Plus Starter 引入 Core，示例复用 Core 的分页与业务异常类型。

默认分页器在自动计数时保留关联表，使一对多分页的总数与列表查询的结果行数一致。应用自建分页器时，可在相应的分页查询中调用 `page.setOptimizeJoinOfCountSql(false)`。

```xml
<dependency>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-starter-mybatis-plus</artifactId>
</dependency>
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>org.projectlombok</groupId>
    <artifactId>lombok</artifactId>
    <scope>provided</scope>
</dependency>
```

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/catalog
    username: ${CATALOG_DB_USER}
    password: ${CATALOG_DB_PASSWORD}
```

在应用的 MySQL 库中创建示例表。

```sql
CREATE TABLE catalog_item (
    id CHAR(32) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    create_id CHAR(32),
    create_time DATETIME(3) NOT NULL,
    update_id CHAR(32),
    update_time DATETIME(3),
    deleted BIT(1) NOT NULL DEFAULT b'0',
    version BIGINT NOT NULL DEFAULT 0
);
```

`BaseEntity` 是空的抽象基类。`CrudEntity` 直接继承它，提供 `create_id`、`create_time`、`update_id`、`update_time`、`version` 和 `deleted` 六个列的映射。

| 实体基类 | 业务 Mapper 继承 | 业务 Service 继承 |
|---|---|---|
| `BaseEntity` | `BaseMapper<T>` | `BaseService<M, T>` |
| `CrudEntity` | `CrudMapper<T>` | `CrudService<M, T>` |

已有实体接入 Base 层时需要继承 `BaseEntity`，主键仍在具体实体上声明。只需要审计列的表可使用 Base 层，由应用声明字段和填充规则。两层都通过 MyBatis-Plus 的 `CrudRepository` 复用通用操作。把业务类放在应用扫描范围内，Mapper 包也可通过 `@MapperScan` 指定。

```java
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import com.joeableframework.mybatisplus.service.CrudService;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Getter
@Setter
@Schema(description = "目录商品")
@TableName(value = "catalog_item")
class CatalogItem extends CrudEntity {
    @Schema(description = "商品 ID")
    @TableId(value = "id")
    private String id;

    @Schema(description = "商品名称", example = "办公椅")
    @TableField(value = "name")
    private String name;
}

@Mapper
interface CatalogItemMapper extends CrudMapper<CatalogItem> {
}

@Service
class CatalogService extends CrudService<CatalogItemMapper, CatalogItem> {
    @Transactional
    public String create(String name) {
        var item = new CatalogItem();
        item.setName(name);
        if (!save(item)) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR);
        }
        return item.getId();
    }

    @Transactional
    public boolean rename(String id, String name) {
        var item = getById(id);
        if (item == null) {
            return false;
        }
        item.setName(name);
        return updateById(item);
    }

    public PageResult<CatalogItem> list(PageQuery query) {
        Integer pageNumber = query.getPage();
        Integer pageSize = query.getPageSize();
        if (pageNumber == null || pageNumber < 1 || pageSize == null || pageSize < 1 || pageSize > 500) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT);
        }
        var result = page(Page.of(pageNumber, pageSize),
                Wrappers.<CatalogItem>lambdaQuery().orderByAsc(CatalogItem::getId));
        return new PageResult<>(result.getRecords(), result.getTotal());
    }
}
```

控制器可用 `R.ok(catalogService.list(query))` 返回分页结果，记录和总数分别位于 `data.items` 和 `data.total`。

生成的 CRUD 为 `String` 主键分配 UUID，并在存在 `deleted` 属性时按 `0` 有效、`1` 已删除来处理。自定义 Mapper SQL 需要显式写出逻辑删除条件。自增主键表可声明 `@TableId(value = "id", type = IdType.AUTO)`。实体更新沿用 `NOT_NULL`，需要清空字段时用 `LambdaUpdateWrapper.set(..., null)`。

`CrudEntity` 的时间由默认 `MetaObjectHandler` 填充。新增时，空的 `createTime` 和 `updateTime` 使用同一时刻，已有值保留。实体更新时刷新 `updateTime`，保留创建信息。仅使用 `UpdateWrapper` 更新时，需要通过 `set` 显式设置 `update_time`。乐观锁冲突时 `updateById` 返回 `false`。

同时引入 Security 时，默认通过 `LoginUserIdProvider` 获取已登录用户的 `sysUserId`。新增时填入空的 `create_id`，服务端已赋值的创建人会保留，创建请求 DTO 省略该字段。生成的 `INSERT` 会包含 `create_id`，未赋值时写入 `NULL`。依赖数据库列默认值的表需核对该行为。

通过 `updateById(entity)` 或 `update(entity, wrapper)` 更新时，已登录用户的 `sysUserId` 会写入 `update_id`。无登录用户时，使用实体中已有的 `updateId`。实体未赋值时，保留数据库中的更新人。带实体更新时由实体写入更新人。仅传 `UpdateWrapper` 或使用自定义 SQL 时，由业务按需设置更新人。

应用声明自己的 `MetaObjectHandler` Bean 后，由该处理器接管填充。

应用可以用 `mybatis-plus.global-config` 下的属性覆盖默认值，也可以声明自己的 `MybatisPlusInterceptor` 来定制插件链。开发时按 Mapper 包设置 `logging.level` 为 `DEBUG` 查看 SQL。

### SQL 表名与列引用

`MyBatisUtil` 可从 JSqlParser 的 `Table` 节点读取去掉引用符的表名，并构造带限定符的列节点。列名使用解析结果或应用提供的单个字段名。

```java
import com.joeableframework.mybatisplus.util.MyBatisUtil;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.SelectItem;

import java.util.List;

var select = (PlainSelect) CCJSqlParserUtil.parse("""
        SELECT * FROM sales.`orders` o
        JOIN sales.customers ON o.customer_id = sales.customers.id
        """);
var orders = select.getFromItem(Table.class);
var customers = (Table) select.getJoins().getFirst().getFromItem();

String tableName = MyBatisUtil.getTableName(orders); // orders
select.setSelectItems(List.of(
        new SelectItem<>(MyBatisUtil.buildColumn(orders, "id")),    // o.id
        new SelectItem<>(MyBatisUtil.buildColumn(customers, "id"))  // sales.customers.id
));
```

## MyBatis 查询数据权限

在使用 Starter Parent 或 BOM 的应用中加入以下依赖。它会引入 MyBatis-Plus Starter，数据库驱动由应用选择。

```xml
<dependency>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-starter-data-scope</artifactId>
</dependency>
```

在 Facade 或 Service 的公开方法上声明 `@DataScope`，方法内通过 MyBatis 执行的多条同步查询都使用该规则。也可标在类上，方法声明优先。通过 Spring Bean 代理调用这些方法。异步任务在自己的线程中调用带注解的 Spring Bean。

```java
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.datascope.authorization.DataScopeEnum;
import com.joeableframework.datascope.authorization.DataScopeGrant;
import com.joeableframework.datascope.authorization.DataScopeProvider;
import java.util.List;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
class CatalogFacade {
    private final CatalogItemMapper mapper;

    CatalogFacade(CatalogItemMapper mapper) {
        this.mapper = mapper;
    }

    @DataScope(orgColumn = "sys_org_code", userColumn = "create_id", ignoreTables = "catalog_category")
    public List<CatalogItem> listVisible() {
        return mapper.selectList(null);
    }
}

@Configuration(proxyBeanMethods = false)
@Profile("data-scope-demo")
class DemoDataScopeConfiguration {
    @Bean
    DataScopeProvider dataScopeProvider() {
        return statementId -> new DataScopeGrant(DataScopeEnum.DEPARTMENT, Set.of("DEMO_ORG"), null);
    }
}
```

为示例业务表添加 `sys_org_code`，或将 `orgColumn` 指向实际的机构列。`userColumn` 指定实际的用户列。Provider 根据服务端已解析的登录授权，为 MyBatis 语句返回一项范围。

| `DataScopeEnum` | 编码 | Provider 提供的授权值 |
|---|---|---|
| `SELF` | `"1"` | 当前用户的 `sysUserId` |
| `DEPARTMENT` | `"2"` | `sysOrgCodes` 中的一个当前部门编码 |
| `SUBTREE` | `"3"` | 应用展开后的当前部门及下级部门 `sysOrgCodes`，按集合精确匹配 |
| `ALL` | `"9"` | 显式全量授权，使用空集合和 `null` 用户 ID |

`DataScopeEnum.fromValue(...)` 对空编码和未知编码返回 `Optional.empty()`。应用可以在这种情况下让 Provider 返回 `null`。机构编码与用户 ID 允许 1–64 位 ASCII 字母、数字、下划线或连字符。提供其他权限类型才适用的字段，或为 `DEPARTMENT` 提供多个编码，会抛出 `IllegalArgumentException`。缺少 Provider、返回 `null` 或受限类型的授权值缺失时，受保护查询返回零行，分页总数为 `0`。

首版支持直接查表和普通的 `INNER JOIN`、`LEFT JOIN`，过滤主表，查询结果映射为扁平对象。关联表的数据权限和写入权限由业务处理。`ignoreTables` 仅用于单表查询，按 SQL 中的表名精确匹配，保留大小写、限定名和引用符。子查询、CTE、集合查询、游标和独立分页 `countId` 会被拒绝。分页使用 MyBatis-Plus 的自动计数。自建 `SqlSessionFactory` 时，应装配 Spring 容器中的 `MybatisPlusInterceptor`。

## Spring Security 基础能力

继承 Starter Parent 或导入 Joeable BOM 的应用可引入以下依赖。

```xml
<dependency>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-starter-security</artifactId>
</dependency>
```

Starter 启用方法授权并提供默认的 `PasswordEncoder`。应用可声明同类型 Bean 接管密码编码。账号查询、身份验证、HTTP 路径授权及过滤链由业务应用装配。需要 Spring Boot 管理 Servlet 安全过滤器注册的应用可同时加入官方 `spring-boot-starter-security`，并声明自己的认证组件和 `SecurityFilterChain`。

应用的认证实现验证身份后，可从服务端账户和授权数据构造登录主体，并将认证结果交给 Spring Security 保存到当前上下文。

```java
import com.joeableframework.security.principal.LoginUser;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.util.Set;

// 在应用的 AuthenticationProvider 完成身份验证后返回认证结果。
var user = new LoginUser("1001", "alice", "Alice", "ORG1", "OPERATOR", Set.of("order:read"));
return UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities());
```

`LoginUser.getName()` 返回账号 `sysUserCode`，`sysUserName` 用于显示，`sysRoleName` 可保存一个当前角色名。`SecurityUtil.getLoginUser()` 返回当前已认证的登录主体，`requireLoginUser()` 用于必须登录的业务方法。角色使用原名，例如 `OPERATOR`，由主体生成 `ROLE_OPERATOR`。权限码区分大小写，`ROLE_` 前缀留给角色。

在经过 Spring 代理调用的 Bean 类或方法上使用 `com.joeableframework.security.annotation` 下的注解。

| 示例 | 要求 |
|---|---|
| `@HasPermission("order:read")` | 具备指定权限 |
| `@HasAnyPermission({"order:read", "order:write"})` | 具备任一权限 |
| `@HasRole("ADMINISTRATOR")` | 匹配指定角色 |
| `@HasAnyRole({"OPERATOR", "ADMINISTRATOR"})` | 匹配任一角色 |
| `@IsAuthenticated` | 当前主体为已认证的 `LoginUser` |

同一注解类型优先取方法声明，不同类型的检查同时生效。已认证的 `ADMINISTRATOR` 可通过前两项的权限检查，角色检查按所声明的角色匹配。

在 Servlet 应用的过滤链中注入 `com.joeableframework.security.handler.SecurityErrorHandler` 并配置错误处理。需要认证挑战头的协议由应用的入口设置相应响应头。

```java
http.exceptionHandling(errors -> errors
        .authenticationEntryPoint(securityErrorHandler)
        .accessDeniedHandler(securityErrorHandler));
```

未认证时返回 HTTP `401`、业务码 `2000`，权限不足返回 HTTP `403`、业务码 `2001`。MVC 调用受保护的方法时也会按同一规则返回 `R`。

### 组合数据库、登录与数据权限

使用 Starter Parent 或导入 Joeable BOM 后，可以按下表在应用 POM 中添加依赖。

| 应用 | 直接引入 | 接入方式 |
|---|---|---|
| 轻量版 | `joeable-starter-security`、`joeable-starter-mybatis-plus` | 账号登录，用 `@IsAuthenticated` 保护业务方法，使用普通 Mapper 查询 |
| 完整版 | `joeable-starter-security`、`joeable-starter-data-scope` | 登录、角色与权限检查，并通过 `DataScopeProvider` 限定查询主表范围。Data Scope 会传递引入 MyBatis-Plus |

两种应用都由业务实现凭证验证和 HTTP 过滤链。轻量版在验证凭证后用三参数构造器建立登录主体。此时 `sysOrgCode` 和 `sysRoleName` 为 `null`，权限集合为空。

```java
var user = new LoginUser("1001", "alice", "Alice");
return UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities());
```

完整版沿用六参数构造器。在上面的 Catalog 示例中，可给 Facade 方法同时声明 `@HasPermission("catalog:read")` 和 `@DataScope`，再用以下 Provider 代替演示用的固定授权。此例为持有目录读取权限的 `OPERATOR` 开放当前部门的数据。

```java
import com.joeableframework.datascope.authorization.DataScopeEnum;
import com.joeableframework.datascope.authorization.DataScopeGrant;
import com.joeableframework.datascope.authorization.DataScopeProvider;
import com.joeableframework.security.util.SecurityUtil;
import java.util.Set;
import org.springframework.context.annotation.Bean;

@Bean
DataScopeProvider dataScopeProvider() {
    String catalogQuery = CatalogItemMapper.class.getName() + ".selectList";
    return statementId -> {
        if (!catalogQuery.equals(statementId)) {
            return null;
        }
        return SecurityUtil.getLoginUser()
                .filter(user -> "OPERATOR".equals(user.getSysRoleName()))
                .filter(user -> user.getPermissions().contains("catalog:read"))
                .filter(user -> user.getSysOrgCode() != null && !user.getSysOrgCode().isBlank())
                .map(user -> new DataScopeGrant(DataScopeEnum.DEPARTMENT, Set.of(user.getSysOrgCode()), null))
                .orElse(null);
    };
}
```

`ADMINISTRATOR` 通过方法权限码检查。受保护查询的全量读取仍由应用的 Provider 显式授予 `DataScopeEnum.ALL`。

## Redis 注解缓存

应用引入 `joeable-starter-cache` 和 `spring-boot-starter-data-redis`。Jackson 3 由 `joeable-starter-core` 提供，也可以单独引入 `spring-boot-starter-jackson`。

当前使用 Spring Boot 默认的 Lettuce 客户端。Redisson 接入需要与 Spring Data Redis 4.2 匹配的正式版适配器 `redisson-spring-data-42`。

```yaml
spring:
  cache:
    type: redis
    redis:
      time-to-live: 10m
```

在应用配置中按缓存名声明需要还原的 Java 类型。以下示例假设应用已定义 `OrderDto`。

```java
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@Configuration(proxyBeanMethods = false)
class OrderCacheConfiguration {

    @Bean
    RedisCacheManagerBuilderCustomizer orderCacheTypes() {
        JsonMapper mapper = JsonMapper.builder().build();
        JavaType orderListType = mapper.getTypeFactory().constructCollectionType(List.class, OrderDto.class);

        return builder -> {
            var orders = builder.getCacheConfigurationFor("orders").orElseGet(builder::cacheDefaults);
            builder.withCacheConfiguration("orders", orders.serializeValuesWith(
                    SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(mapper, OrderDto.class))));

            var orderLists = builder.getCacheConfigurationFor("orderLists").orElseGet(builder::cacheDefaults);
            builder.withCacheConfiguration("orderLists", orderLists.serializeValuesWith(
                    SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(mapper, orderListType))));
        };
    }
}
```

返回 `OrderDto` 的方法使用 `@Cacheable("orders")`，返回 `List<OrderDto>` 的方法使用 `@Cacheable("orderLists")`。同一缓存名的读取和更新方法需使用兼容的值类型。

默认缓存读写普通 Jackson 3 JSON。未绑定类型时，JSON 对象读回为 `Map`，数组读回为 `List`。需要还原 DTO、泛型元素或 `Long` 等具体 Java 类型时，应为该缓存名声明对应类型。

从按方法推断类型的实现升级时，先为相关缓存名添加绑定。沿用原缓存名、键前缀和兼容的值类型，即可读取现有普通 JSON 缓存。

## Lock4j 分布式锁

需要分布式锁的应用在 `joeable-starter-cache` 基础上显式引入 `com.baomidou:lock4j-redis-template-spring-boot-starter` 和 `org.springframework.boot:spring-boot-starter-data-redis`。继承 Starter Parent 或导入 Joeable BOM 后可省略版本。AOP 由 `joeable-starter-core` 提供，单独使用 Cache 的应用可添加 `org.springframework.boot:spring-boot-starter-aspectj`。

通过 `spring.data.redis.*` 配置连接。Lock4j 复用 Spring Boot 的 `StringRedisTemplate`，可与任意缓存引擎一起使用，也可用于仅需要分布式锁的应用。

在由其他 Bean 调用的 Spring 服务方法上使用 `@Lock4j`，以第一个参数作为订单锁的键。

```java
import com.baomidou.lock.annotation.Lock4j;

@Lock4j(name = "order:submit", keys = "#p0", acquireTimeout = 1000, expire = 10000)
public void submitOrder(Long orderId) {
    // 执行订单提交
}
```

`acquireTimeout` 是获取锁的等待时间，`expire` 是锁的租期，两个参数均以毫秒计。示例的等待时间为 1 秒，租期为 10 秒。业务应根据临界区的最长执行时间设置租期。
