# HTTP 客户端

Forest 将远程 HTTP 调用声明为 Java 接口。应用通过注入客户端发起请求，并通过 Jackson 在请求对象、JSON 与返回对象之间转换。

## 引入依赖

继承 `joeable-starter-parent` 或导入 `joeable-dependencies` 后，添加以下依赖。

```xml
<dependency>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-starter-forest</artifactId>
</dependency>
```

该 Starter 可独立用于非 Web 应用，引入 Forest 和 Spring Boot Jackson。无需引入 Core、文件存储或 MVC。

## 注册客户端

```java
import com.dtflys.forest.springboot.annotation.ForestScan;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ForestScan(basePackageClasses = CatalogClient.class)
class ClientConfiguration {
}
```

在 `forest.variables.catalogBaseUrl` 中引用环境变量。启动前将该变量设为商品服务的基础地址。

```yaml
forest:
  variables:
    catalogBaseUrl: ${CATALOG_BASE_URL}
```

## 声明请求

假设商品服务接受 `ProductQuery` 并返回商品数组。把接口放在上一步扫描的包中，查询对象和 `ProductDto` 由调用方按远端协议定义。

```java
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;

import java.util.List;

public interface CatalogClient {

    @Post("${catalogBaseUrl}/products")
    List<ProductDto> listProducts(@JSONBody ProductQuery query);
}
```

按类型注入 `CatalogClient`。调用 `catalogClient.listProducts(query)` 时，Forest 将查询对象写入请求体，并把响应中的数组元素转换为 `ProductDto`。

## JSON 转换

默认的 `joeableForestJsonConverter` 复用应用的 Jackson 3 `JsonMapper`。单独接入时使用 Spring Boot 或应用提供的配置。与 [Core](../core/json.md) 同时使用时，日期、时区和十进制数等格式沿用 Core 对同一个 Mapper 的定制。

应用可提供自己的 `ForestJsonConverter` Bean，或通过 `forest.converters.json.type` 指定实现类。任一方式都会让默认转换器退让。单独调整 Forest 的日期格式不影响应用 Mapper，清空格式后恢复应用配置。

## 验证客户端

如果应用启动后找不到客户端，先检查扫描包。如果请求已发出但日期或小数不符合预期，核对 Forest 使用的转换器和应用的 `JsonMapper`。

在仓库根目录执行 `mvn -B -pl :joeable-starter-forest -am test` 验证自动装配与 JSON 转换。
