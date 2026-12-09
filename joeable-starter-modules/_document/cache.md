# Redis 缓存与分布式锁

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
