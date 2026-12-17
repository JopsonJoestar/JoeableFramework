# Redis 缓存与分布式锁

当同一份查询结果会被反复读取时，可以用 Spring Cache 减少读取开销。多个应用实例需要协调同一项操作时，可以单独引入 Lock4j。两者共用 Redis 连接配置。

## Redis 注解缓存

应用引入 `joeable-starter-cache` 和 `spring-boot-starter-data-redis`。Jackson 3 由 `joeable-starter-core` 提供，也可以单独引入 `spring-boot-starter-jackson`。

应用可使用 Spring Boot 默认的 Lettuce 客户端。`spring.cache.type` 需要显式配置，选择 `redis` 后，符合条件的应用会装配 Redis 缓存配置。提供自定义 `RedisCacheConfiguration` 时，该部分默认配置退让。

```yaml
spring:
  cache:
    type: redis
    redis:
      time-to-live: 10m
```

## 自动装配条件

| 用途 | 生效条件 | 自定义方式 |
| --- | --- | --- |
| 启用缓存注解 | 显式配置 `spring.cache.type`，值不为 `false` | `simple` 使用本地缓存，`none` 不存放结果。应用可提供自己的 `CacheManager` |
| 操作 Redis | 存在 Spring Data Redis、Jackson 3 和 Boot 的 Data Redis 自动配置类，并提供连接工厂 | 声明同名 `redisTemplate` Bean 接管模板 |
| Redis 注解缓存的 JSON 格式 | 存在 Redis 和 Jackson 3，缓存类型为 `redis` | 提供 `RedisCacheConfiguration` 时，Starter 的缓存定制器退让 |

`redisTemplate` 的键、Hash 键按字符串处理，值和 Hash 值使用 JSON。模板优先使用可唯一确定的 `JsonMapper`，否则使用新建的映射器。模板装配不依赖缓存类型。默认缓存和预先声明的命名缓存都使用 JSON 值，保留各自的过期时间。

## 按缓存名绑定返回类型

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

同一缓存名应对应一致的值类型。验证时先查询一次，再用相同参数读取缓存，检查返回对象及列表元素的 Java 类型。要定位缓存名、过期时间和清理策略的实际配置，可查看 [ECWMS 用户展示缓存](../../../ecwms/configuration/index.md#用户展示缓存)。

## Lock4j 分布式锁

需要分布式锁的应用在 `joeable-starter-cache` 基础上显式引入 `com.baomidou:lock4j-redis-template-spring-boot-starter` 和 `org.springframework.boot:spring-boot-starter-data-redis`。继承 Starter Parent 或导入 Joeable BOM 后可省略版本。需要 AspectJ 时显式引入 `org.springframework.boot:spring-boot-starter-aspectj`。Logging 和 Data Scope Starter 已包含该依赖，Core 和 Web 均不传递引入。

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

## 验证缓存

模块测试用非 Web 上下文和模拟连接工厂核对装配条件、Bean 退让、键值序列化、集合与空值处理。执行 `mvn -B -pl :joeable-starter-cache -am test` 无需启动 Redis。

验证实际命中和失效时，使用接入应用的本地 Docker 环境。首次读取后检查对应缓存键和有效期，重复读取并核对业务结果。修改数据并提交后，检查旧值是否按应用约定失效，下一次读取是否返回更新后的结果。

## 常见问题

**缓存命中后得到 Map，如何恢复业务类型？** 检查缓存名是否与类型绑定一致。集合还需提供元素类型。自定义序列化器时，应使用与写入端一致的配置。

**不同实例同时处理了同一个对象，先查哪里？** 核对两边计算出的锁名与键值、使用的 Redis 实例和实际处理耗时。若处理时间超过租期，需要重新评估租期和业务幂等约束。
