# JoeableFramework

Joeable 是一套基于 Spring Boot 的 Java 业务系统开发框架，旨在用精简的工程结构降低新项目的搭建成本。它将通用后台能力封装为可复用的 Starter，让多个 Web 应用共享同一套基础能力，并各自扩展业务逻辑、管理配置和独立部署。

## Core 基础能力

`joeable-starter-core` 提供 Forest、dom4j、MapStruct 和 TransmittableThreadLocal。版本由 `joeable-dependencies` 管理。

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
