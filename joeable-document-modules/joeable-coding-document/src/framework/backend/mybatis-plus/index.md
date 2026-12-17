# 数据库访问与 CRUD

`joeable-starter-mybatis-plus` 提供两套表级基类和默认的分页、乐观锁、审计、逻辑删除配置。下面以商品目录表为例，完成一次从建表到查询的接入。

## 引入依赖

业务应用继承 Starter Parent 或导入 Joeable BOM 后，添加以下依赖。MySQL 驱动由应用选择。MyBatis-Plus Starter 引入 Core，示例复用 Core 的分页与业务异常类型。后台任务可直接使用，无需引入 Servlet 或 MVC。提供 HTTP 接口时按需引入 [Web Starter](../web/index.md)。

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

配置可连接的示例数据库，用户名和密码从本机环境读取。

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/catalog
    username: ${CATALOG_DB_USER}
    password: ${CATALOG_DB_PASSWORD}
```

## 选择实体基类

`BaseEntity` 是空的抽象基类。`CrudEntity` 直接继承它，提供 `create_id`、`create_time`、`update_id`、`update_time`、`version` 和 `deleted` 六个列的映射。

| 实体基类 | 业务 Mapper 继承 | 业务 Service 接口 | Service 实现继承 |
|---|---|---|---|
| `BaseEntity` | 项目 `BaseMapper<T>` | 按业务声明方法 | `BaseService<M, T>` |
| `CrudEntity` | `CrudMapper<T>` | 继承 `ICrudService<T>` | `CrudService<M, T>` |

选择基础层时，实体继承 `BaseEntity`，主键仍在具体实体上声明。只需要审计列的表可使用 Base 层，由应用声明字段和填充规则。两层都通过 MyBatis-Plus 的 `CrudRepository` 复用通用操作。把业务类放在应用扫描范围内，Mapper 包也可通过 `@MapperScan` 指定。

表级 Mapper 和 Service 按上表配套使用。联表查询定义在主表 Mapper 中，SQL 写入 Mapper XML，按需返回查询投影。单条查询返回 `Optional<T>`，业务 Facade 负责转换公开响应。

## 建立商品目录

使用 `CrudEntity` 时，在业务表中提供六个公共列。以下示例只在独立的示例库中使用。

```sql
CREATE TABLE catalog_item (
    id CHAR(32) PRIMARY KEY,
    name VARCHAR(100) NULL,
    create_id CHAR(32),
    create_time DATETIME(3) NULL,
    update_id CHAR(32),
    update_time DATETIME(3),
    deleted BIT(1) NULL DEFAULT b'0' COMMENT '0 有效，NULL 已删除',
    version BIGINT NULL DEFAULT 0
);
```

### 定义实体与 Mapper

为业务表声明自己的主键列。以下片段使用 Lombok、MyBatis-Plus 的映射注解和 Joeable 的 `CrudEntity`、`CrudMapper`。

```java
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
```

Starter 默认使用 `IdType.ASSIGN_UUID` 为 `String` 主键分配 UUID，实体只需用 `@TableId(value = "id")` 声明实际列名。自增主键表可声明 `@TableId(value = "id", type = IdType.AUTO)`。

### 编写 Service

服务接口继承 `ICrudService<CatalogItem>`，实现继承 `CrudService<CatalogItemMapper, CatalogItem>`。单表写入可复用 `save`，多表业务由 Facade 确定事务边界。下面假定名称已在入口校验。

```java
interface ICatalogService extends ICrudService<CatalogItem> {
    String create(String name);
}

@Service
class CatalogService extends CrudService<CatalogItemMapper, CatalogItem>
        implements ICatalogService {
    @Override
    public String create(String name) {
        var item = new CatalogItem();
        item.setName(name);
        if (!save(item)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        return item.getId();
    }
}
```

创建完成后用 `getOptById(id)` 读取记录，核对名称、主键和初始版本。执行 `deleteById(id)` 后按主键读取应返回空。同一实体的完整资料、单列和批量写入请按任务选择下方指南。

### 复用查询能力

`ICrudService` 定义业务服务可调用的方法。`CrudService` 继承 MyBatis-Plus 的 `getOneOpt(condition, throwEx)` 和指定批次大小的布尔批量方法。业务实现只需补充表级条件和返回字段。

分页查询先构造带有字段投影、访问范围、筛选和稳定排序的 `filter`，再调用 `return listPage(query, filter);`。`listPage` 读取 `page` 和 `pageSize`，将结果映射为 `items` 和 `total`。见[条件查询与分页](./query.md)。

`listByIds(ids)` 收到空集合时直接返回空列表。按外键构造 `IN` 条件时，先明确空集合的业务含义，避免省略条件后扩大查询范围。

## 自动装配与扩展

存在单一候选数据源且类路径包含 MyBatis-Plus 拦截器时，框架在默认配置中依次加入乐观锁、防全表写入和分页拦截器。应用声明自己的 `MybatisPlusInterceptor` 时，应检查需要的插件是否齐全。自定义 `MetaObjectHandler` 会接管字段填充。

| 任务 | 指南 |
| --- | --- |
| 条件筛选、排序、联表计数 | [条件查询与分页](./query.md) |
| 保存资料、清空字段、处理并发修改 | [数据写入与并发控制](./write.md) |
| 批量操作并检查逐条结果 | [批量数据操作](./batch.md) |
| 根据组织和登录用户限制查询 | [查询数据权限](../data-scope/index.md) |

在仓库根目录执行 `mvn -B -pl :joeable-starter-mybatis-plus -am test`，验证映射、默认策略和 Service 行为。
