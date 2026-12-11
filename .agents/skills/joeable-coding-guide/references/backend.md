# 后端编码规范

## 强制

### 业务分层与类型命名

HTTP 业务调用链为 `Controller → Facade → Service → Mapper`。消息入口负责报文解码、确认与重试，任务入口负责触发与领取。按现有协议处理 ACK 与业务事务提交的先后顺序，入口适配后将业务处理交给 Facade。

| 层 | 职责 | 命名 |
| --- | --- | --- |
| Controller | 适配 HTTP，负责参数绑定、Bean Validation、入口功能权限校验和响应。 | `<业务名>Controller` |
| Facade | 使用可信的调用身份校验业务对象归属、主从关系和当前状态。编排多个 Service 或远程调用，负责状态流转、主从写入和完整业务写事务。 | 接口 `I<业务名>Facade`，实现 `<业务名>Facade` |
| Service | 封装单实体或单一读模型的数据操作，包括筛选、排序、分页、行锁和条件更新。新增持久化模型实行一个 Mapper 对应一个 Service，主表和明细分别维护。 | 接口 `I<业务名>Service`，实现 `<业务名>Service` |
| Mapper | 定义数据库访问、执行 SQL 并映射结果。简单单表操作沿用 MyBatis-Plus，复杂 SQL 按[数据库编码规范](database.md)选型。 | 接口 `<业务名>Mapper` |

**示例**

修改订单及明细时，Facade 通过主表和明细 Service 读取数据，校验单据归属、明细与主单的关系及当前状态，再在同一业务写事务内调用两个 Service 保存。明细查询接收主单 ID，由明细 Service 构造查询条件。

### Controller 与 Facade 方法命名

Controller 的业务入口、Facade 接口和实现统一采用 `do<动作>[用途或条件]` 命名。`do` 小写，后续词组使用大驼峰。同一业务动作在 Controller 和 Facade 使用相同的方法名。

| 场景 | 命名约定 |
| --- | --- |
| 分页列表 | 主列表用 `doPageGrid`。其他分页按用途命名，例如 `doPageGridArchived`。 |
| 非分页列表 | 使用 `doList*`，例如 `doList`、`doListOptions`、`doListByOrgId`。 |
| 单笔查询 | 按主键用 `doGetById`，其他查询按条件命名，例如 `doGetByCode`。 |
| 新增 | `doCreate` |
| 按主键编辑 | `doUpdateById` |
| 按主键删除 | `doDeleteById`，按多个主键批量删除用 `doDeleteByIds` |
| 重置密码 | `doResetPwd` |
| 按主键启用或停用 | `doEnabledById` |
| 按主键审核或撤审 | `doAuditById` |
| 导入、导出、打印 | `doImport`、`doExport`、`doPrint` |

其他业务动作按同一格式命名。需要区分查询用途、筛选条件或操作范围时，再补充能表达业务含义的后缀。

### Service 方法命名

Service 接口和实现的自定义方法统一使用小驼峰命名。以数据操作动词开头，按需补充对象、用途和 `By<条件>`。方法名应体现查询结果的形态或写入的作用范围。

| 场景 | 命名 | 示例 |
| --- | --- | --- |
| 单笔查询 | `get*` | `getById`、`getByCode` |
| 非分页列表 | `list*` | `listByParentId`、`listEnabledByOrgId` |
| 分页查询 | 主列表用 `listPage`，按用途或条件扩展为 `listPage*` | `listPage`、`listPageByOrgId` |
| 计数 | `count*` | `countByRoleId` |
| 判断是否存在 | `exists*` | `existsByCode` |
| 插入 | `insert*` | `insertUser`、`insertBatch` |
| 更新 | 界面按主键编辑保存用 `updateEntityById`，通用主键更新用 `updateById`，专用或条件更新用 `update*` 表达写入内容或条件 | `updateEnabledById`、`updatePwdHashById` |
| 删除 | 单主键删除用 `deleteById`，其余用 `delete*` 表达范围 | `deleteByIds`、`deleteByParentId` |

其他数据操作沿用这套命名方式。确实执行行锁的读取可加 `ForUpdate` 后缀，例如 `getByIdForUpdate`。继承的 MyBatis-Plus 方法沿用原 API，满足需求时直接复用。跨层方法各自表达职责，例如 Facade 的 `doResetPwd` 调用 Service 的 `updatePwdHashById`。

**分页查询示例**　`GET /rights/sys-user/page` 经 Controller 和 Facade 的 `doPageGrid` 调用 Service 的 `listPage`。Service 组装筛选和排序条件后调用通用分页方法。

**界面编辑保存示例**　`POST /rights/sys-user/update-by-id` 经 Controller 和 Facade 的 `doUpdateById` 调用 Service 的 `updateEntityById`。Facade 在业务事务内读取有效用户，通过 `toEntity` 将允许编辑的字段映射到 `@MappingTarget` 实体，并处理写入结果。SysUser 查不到有效记录时返回 `3001`，更新零行时返回 `3002`。写入字段和并发处理遵循[更新字段与并发控制](database.md#更新字段与并发控制)。

### HTTP 接口路径与映射

- 接口路径采用 `/<业务模块>/<业务对象>/<操作>`。类级 `@RequestMapping` 声明前两段。业务模块取 `modules` 下的领域包名，例如 `modules.rights` 中的 `rights`，系统用户的类级路径为 `/rights/sys-user`。路径统一小写，多词段用短横线连接。
- 方法级映射声明 `/<操作>`。通用动作引用 `RequestPathConstant`，专用动作直接声明动作路径。例如 `@GetMapping(RequestPathConstant.PAGE)` 对应 `GET /rights/sys-user/page`。查询使用 `GET`，写入使用 `POST`。
- 同一布尔状态共用一条写入接口。`POST /audit` 的必填参数 `audit` 为 `true` 表示审核，`false` 表示撤审。`POST /enabled` 的必填参数 `enabled` 为 `true` 表示启用，`false` 表示停用。DTO 使用 `Boolean` 字段和 `@NotNull` 声明必填，`false` 为合法值。

### 实体字段转换

每个持久化实体的字段转换使用独立的 MapStruct 接口，命名为 `<实体名>Convert`，放在对应业务域的 `convert` 包。主表和明细实体分别维护各自的 Convert。同一实体的创建入参、编辑入参、列表和详情映射集中在该 Convert。编辑时使用 `@MappingTarget` 更新现有实体，并明确允许写入的字段。业务校验、密码编码和事务由 Facade 处理。

创建映射可用 `constant` 设置固定初值，用 `defaultValue` 补充接口约定的缺省值。依赖当前身份、业务状态或配置的默认值由 Facade 决定。主键、审计、版本和逻辑删除标记遵循[数据库编码规范](database.md)中的 Starter 生成和填充规则。

**正例**　`SysUserConvert` 使用 `SysUser toEntity(SysUserCreateParam param)` 创建实体。创建时用 `constant = "0"` 设置 `loginFailCount`，用 `defaultValue = "true"` 设置缺省的 `enabled`，显式传入 `false` 时按原值映射。编辑已有实体使用 `void toEntity(SysUserUpdateParam param, @MappingTarget SysUser user)`，列表和详情输出使用 `toRow` 和 `toDetail`。

### 数据对象使用 Lombok 类和标准访问器

接口 DTO、持久化实体和内部数据模型统一定义为 Lombok 类。可变对象使用 `@Getter` 和 `@Setter`，根据绑定框架的要求提供构造器。不变对象使用 `@Value`，构造校验和集合复制写在显式构造器中。调用方使用标准 JavaBean getter，例如 `getOrderCode()`。现有链式 setter 按既有接口契约处理。

DTO 的单字段 Bean Validation 约束写在字段声明处。继承字段的公共约束写在声明这些字段的基类。输入需要先规范化再校验时，在赋值环节完成处理，例如在账号入参的 setter 去除首尾空白。

**正例**

```java
@Getter
@Setter
@Schema(description = "订单查询条件")
public class OrderLookupQuery {
    @Schema(description = "订单编号")
    private String orderCode;
}
```

**反例**

```java
public record OrderLookupQuery(String orderCode) {}
```

### 数据对象属性使用包装类型

DO、DTO、VO 和内部数据模型中，可用 Java 基本类型表达的属性使用对应包装类型。RPC 的基本类型参数和返回值也使用对应包装类型。局部计算优先使用基本类型。

必填属性由调用方显式赋值，在构造或入参边界校验。可选属性缺省时保留 `null`，`false` 和 `0` 是有效业务值。接口约定的默认值在绑定、创建映射或业务入口应用，并与接口文档一致。已有默认值按既有接口契约处理。

**正例**

```java
@Value
@Schema(description = "任务执行结果")
public class TaskResult {
    @Schema(description = "任务是否成功")
    Boolean success;

    @Schema(description = "任务执行耗时，毫秒", example = "25")
    Long durationMs;
}
```

### 对象和字段提供 OpenAPI 说明

在数据对象的类和数据字段上使用 `io.swagger.v3.oas.annotations.media.Schema`，用 `description` 说明业务含义。存在明确示例或默认值时，填写与实际契约一致的 `example` 或 `defaultValue`。

**正例**

```java
@Value
@Schema(description = "订单摘要")
public class OrderSummary {
    @Schema(description = "订单编号", example = "ORD-1001")
    String orderCode;
}
```

**反例**

```java
@Value
@Schema(description = "OrderSummary")
public class OrderSummary {
    String orderCode;
}
```

### 字段和参数使用有明确业务含义的名称

字段、方法参数和构造参数的名称必须表达它们在当前场景中的业务含义，让读者仅看名称就能理解它代表什么。

同一资源的实体、输入模型和公开输出使用一致的业务前缀。同一业务字段在 Java 公开模型、JSON 和前端 API 类型中使用相同名称，例如 `orderCode`。

**正例**

```java
DataScopeEnum dataScope;
```

**反例**

```java
DataScopeEnum type;
```

### 查询与写入入参命名

Controller 接收一至两个独立的简单非敏感参数时，优先使用 `@RequestParam` 直接声明参数及校验约束。涉及结构化数据、跨字段校验或密码等敏感字段时，使用 `@RequestBody` 接收请求体对象。

输入类型的包结构沿用目标模块，例如 `domain.dto.param`。

| 职责 | 命名 | 示例 |
| --- | --- | --- |
| 分页查询 | 使用 `<业务名>PageQuery` 并继承 Core 的 `PageQuery`。 | `OrderPageQuery` |
| 创建 | `<业务名>CreateParam` | `OrderCreateParam` |
| 完整编辑 | `<业务名>UpdateParam` | `OrderUpdateParam` |
| 专用操作 | `<业务名><动作>Param` | `OrderCancelParam` |

非分页查询超过两个筛选参数时，使用专用查询类型，禁止用 `Map` 代替。

### 业务流程控制与事务回滚

- 查询无记录、账号重复、当前状态不允许操作等预期业务分支，在无需回滚时使用返回值和条件判断。遵循阿里巴巴《Java 开发手册》的异常处理要求，禁止通过抛出或捕获异常驱动这些分支。Service 用 `Optional`、`boolean` 等表达数据操作结果，Facade 按接口契约返回业务结果。
- 业务写事务需要撤销已完成的写入时，可抛出符合回滚规则的异常，并让异常传播出事务边界。Spring 声明式事务默认在 `RuntimeException` 或 `Error` 传播出事务方法时回滚，受检异常可通过 `rollbackFor` 纳入回滚。若在事务内捕获异常并返回失败，先调用 `TransactionAspectSupport.currentTransactionStatus().setRollbackOnly()` 标记回滚。数据库和远程依赖等运行故障沿用统一异常处理。

**正例**　写入前查到账号重复，Facade 直接返回业务失败。主表已写入且明细保存失败时，Facade 抛出符合回滚规则的异常，撤销整笔事务内的写入。

### 统一日志入口

普通 Java 业务类使用 Lombok 的 `@Slf4j`（`lombok.extern.slf4j.Slf4j`），通过生成的 `log` 调用 SLF4J。访问日志和恢复日志等需要固定类别时，沿用已有命名 Logger。容器控制台日志由 `ConsoleAppender` 输出。应用代码禁止使用 `System.out`、`System.err` 或 `printStackTrace()` 输出日志。

### 常量按模块和工程职责归类

共享常量放在所属模块的 `constant` 包，按工程职责归类。常量类统一以 `Constant` 结尾。仅供单个类使用的常量，在该类内就近定义。

**示例**

- Core 的 `XFileConstant` 定义公开和私有文件目录以及默认本地存储平台。
- Security 的 `SecurityConstant` 定义角色前缀和管理员角色名。

### 显式配置线程池

禁止使用 `Executors` 的线程池工厂方法创建线程池。优先复用满足业务需求的现有执行器。Spring 应用确需新建普通线程池时，优先将 `ThreadPoolTaskExecutor` 注册为 Bean。纯 Java 场景，或需要直接管理 JDK 执行器生命周期时，使用 `ThreadPoolExecutor`，由创建方负责关闭。新建普通线程池须明确核心线程数、最大线程数、队列容量和拒绝策略。

**说明**

`ThreadPoolTaskExecutor` 内部使用 `ThreadPoolExecutor`。注册为 Spring Bean 后，Spring 负责初始化和关闭。它的默认队列容量很大，仍须显式设置。

- `Executors.newFixedThreadPool(...)` 和 `Executors.newSingleThreadExecutor()` 使用默认容量为 `Integer.MAX_VALUE` 的队列。任务提交持续快于处理时，积压可能耗尽内存。
- `Executors.newCachedThreadPool()` 的最大线程数为 `Integer.MAX_VALUE`。大量任务同时阻塞时，线程数可能迅速增长，耗尽系统线程或内存。
- `Executors.newScheduledThreadPool(...)` 和 `Executors.newSingleThreadScheduledExecutor()` 使用无界延迟队列。直接创建 `ScheduledThreadPoolExecutor` 也有这一特性。持续动态提交延迟任务时，应在提交端限制待调度数量。

**正例**

在 Spring 配置类中显式配置线程池。以下数值用于示例，实际参数按任务负载和服务容量确定。

```java
@Bean
ThreadPoolTaskExecutor exampleTaskExecutor() {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setCorePoolSize(2);
    executor.setMaxPoolSize(4);
    executor.setQueueCapacity(64);
    executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
    return executor;
}
```

纯 Java 场景可直接创建 `ThreadPoolExecutor`。创建方在执行器生命周期结束时调用 `shutdown()`。

```java
ExecutorService executor = new ThreadPoolExecutor(
        2, 4, 30, TimeUnit.SECONDS,
        new ArrayBlockingQueue<>(64),
        new ThreadPoolExecutor.AbortPolicy());
```

**反例**

```java
ExecutorService executor = Executors.newFixedThreadPool(4);
```

这里只限制了工作线程数。任务持续积压时，队列仍可能耗尽内存。使用 `ThreadPoolTaskExecutor` 时只设置最大线程数、仍沿用默认队列，也会有队列积压的风险。

## 推荐

### 实体、非分页查询与输出命名

| 职责 | 命名 | 示例 |
| --- | --- | --- |
| 持久化实体 | 直接使用 `<业务名>`。 | `Order` |
| 非分页查询 | `<业务名><用途>Query` | `OrderLookupQuery` |
| 列表与详情 | 列表用 `<业务名>Row`，详情有独立字段契约时用 `<业务名>Detail`，字段契约相同时复用 `Row`。 | `OrderRow`、`OrderDetail` |
| 专用输出 | 树、选项、操作结果和统计报告分别使用 `Tree`、`Option`、`Result`、`Report` 后缀。 | `OrgTree`、`OrderTypeOption`、`OrderImportResult`、`OrderStatisticsReport` |
