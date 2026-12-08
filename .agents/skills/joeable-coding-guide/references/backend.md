# 后端编码规范

## 强制

### 数据对象使用 Lombok 类和标准访问器

接口 DTO、持久化实体和内部数据模型统一定义为 Lombok 类。可变对象使用 `@Getter` 和 `@Setter`，根据绑定框架的要求提供构造器。不变对象使用 `@Value`，构造校验和集合复制写在显式构造器中。调用方使用标准 JavaBean getter，例如 `getOrderCode()`。现有链式 setter 按既有接口契约处理。

**正例**

```java
@Getter
@Setter
@Schema(description = "订单查询条件")
public class OrderQuery {
    @Schema(description = "订单编号")
    private String orderCode;
}
```

**反例**

```java
public record OrderQuery(String orderCode) {}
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

**正例**

```java
DataScopeEnum dataScope;
```

**反例**

```java
DataScopeEnum type;
```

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
