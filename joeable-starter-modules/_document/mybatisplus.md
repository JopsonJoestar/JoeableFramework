# MyBatis-Plus 数据库 Starter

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
    name VARCHAR(100) NULL,
    create_id CHAR(32),
    create_time DATETIME(3) NULL,
    update_id CHAR(32),
    update_time DATETIME(3),
    deleted BIT(1) NULL DEFAULT b'0',
    version BIGINT NULL DEFAULT 0
);
```

如果已按旧示例建表，先用 `SHOW CREATE TABLE catalog_item` 核对实际定义，再通过独立迁移用 `MODIFY COLUMN` 放宽相应列的可空性。

`BaseEntity` 是空的抽象基类。`CrudEntity` 直接继承它，提供 `create_id`、`create_time`、`update_id`、`update_time`、`version` 和 `deleted` 六个列的映射。

| 实体基类 | 业务 Mapper 继承 | 业务 Service 接口 | Service 实现继承 |
|---|---|---|---|
| `BaseEntity` | 项目 `BaseMapper<T>` | 按业务声明方法 | `BaseService<M, T>` |
| `CrudEntity` | `CrudMapper<T>` | 继承 `ICrudService<T>` | `CrudService<M, T>` |

已有实体接入 Base 层时需要继承 `BaseEntity`，主键仍在具体实体上声明。只需要审计列的表可使用 Base 层，由应用声明字段和填充规则。两层都通过 MyBatis-Plus 的 `CrudRepository` 复用通用操作。把业务类放在应用扫描范围内，Mapper 包也可通过 `@MapperScan` 指定。

表级 Mapper 和 Service 按上表配套使用。联表查询定义在主表 Mapper 中，SQL 写入 Mapper XML，按需返回查询投影。单条查询返回 `Optional<T>`，业务 Facade 负责转换公开响应。

| 方法 | 返回值与行为 |
| --- | --- |
| `getOptById(Serializable id)` | 返回 `Optional<T>`。记录不存在或已逻辑删除时返回 `Optional.empty()`。 |
| `getOneOpt(Wrapper<T> condition)` | 返回 `Optional<T>`。无匹配返回空，匹配多条时抛出 `TooManyResultsException`。 |
| `getOneOpt(Wrapper<T> condition, boolean throwEx)` | 返回 `Optional<T>`。无匹配返回空，匹配多条时 `true` 抛出异常，`false` 返回首条。 |
| `exists(Wrapper<T> condition)` | 执行普通存在性查询，命中返回 `true`。 |
| `count(Wrapper<T> condition)` | 返回符合条件的记录数 `long`。 |
| `listByIds(Collection<? extends Serializable> ids)` | 返回 `List<T>`。参数为 `null` 或空集合时直接返回空列表。 |
| `list(Wrapper<T> condition)` | 按条件返回 `List<T>`，无匹配返回空列表。 |
| `listPage(PageQuery query, Wrapper<T> condition)` | 使用请求页码和条数分页，返回 `PageResult<T>`。筛选和排序由 `Wrapper` 指定。 |
| `save(T entity)` | 返回新增是否成功。生成的主键回填到传入实体。 |
| `saveBatch(Collection<T> entities)`、`saveBatch(Collection<T> entities, int batchSize)` | 批量新增，返回原生 `boolean` 结果。 |
| `saveBatchResults(Collection<T> entities)` | 批量新增并返回 `List<BatchResult>`，默认批次大小为 `1000`。 |
| `saveBatchResults(Collection<T> entities, int batchSize)` | 按指定批次大小新增并返回明细。 |
| `saveOrUpdate(T entity)` | 按主键查询结果决定新增或更新，返回原生写入结果。 |
| `saveOrUpdateBatch(Collection<T> entities)`、`saveOrUpdateBatch(Collection<T> entities, int batchSize)` | 按主键逐条新增或更新，返回原生 `boolean` 结果。 |
| `saveOrUpdateBatchResults(Collection<T> entities)` | 按主键逐条判断新增或更新，返回 `List<BatchResult>`，默认批次大小为 `1000`。 |
| `saveOrUpdateBatchResults(Collection<T> entities, int batchSize)` | 按指定批次大小执行保存或更新并返回明细。 |
| `updateById(T entity)` | 按主键覆盖完整实体的可更新字段，使用实体版本。更新零行返回 `false`。 |
| `updateBatchById(Collection<T> entities)`、`updateBatchById(Collection<T> entities, int batchSize)` | 按主键批量覆盖完整实体的可更新字段，返回原生 `boolean` 结果。 |
| `updateBatchResultsById(Collection<T> entities)` | 批量覆盖完整实体并返回 `List<BatchResult>`，默认批次大小为 `1000`。 |
| `updateBatchResultsById(Collection<T> entities, int batchSize)` | 按指定批次大小覆盖完整实体并返回明细。 |
| `update(T entity, Wrapper<T> condition)` | 使用完整实体的可更新字段，Wrapper 指定匹配范围。沿用实体版本和审计填充，更新零行返回 `false`。 |
| `update(Wrapper<T> condition)` | 按 Wrapper 显式指定的条件和列更新，更新零行返回 `false`。 |
| `deleteById(Serializable id)` | 返回删除是否成功，按实体的逻辑删除配置执行。删除零行返回 `false`。 |
| `deleteByIds(Collection<? extends Serializable> ids)` | 按 ID 批量删除，沿用逻辑删除和审计填充。空集合或删除零行返回 `false`，至少删除一行返回 `true`。 |
| `delete(Wrapper<T> condition)` | 委托原生条件删除。`CrudEntity` 的逻辑删除 SQL 写入删除标志，至少删除一行返回 `true`。 |

布尔批量方法的单参重载默认每批 `1000` 条，参数为 `null` 或空集合时返回 `false`。指定批次大小的重载使用 `CrudRepository` 原生实现。部分记录因版本冲突更新零行时，仍可能返回 `true`。

明细方法均委托 MyBatis-Plus 的批量 Mapper，保留原生分组结果。参数为 `null` 或空集合时返回空列表。两类批量方法的 `batchSize` 须大于 `0`。要使用乐观锁，更新实体需携带各自的旧版本。新增和更新按原有规则触发审计填充。

每组结果中的 `getParameterObjects()` 和 `getUpdateCounts()` 按顺序对应。`0` 表示该条写入未命中，`Statement.SUCCESS_NO_INFO` 表示驱动确认执行但未提供影响行数。批量方法使用 Spring 事务，数据库异常向上传递并触发回滚。需要整批成功时，Facade 在同一事务内检查明细，并在发现失败时抛出异常。 [MyBatis-Plus 批量结果](https://baomidou.com/guides/batch-operation/#返回值说明)

业务 Service 构造 Wrapper，并通过 `set` 显式写入需要清空的字段。条件写入沿用 Starter 默认的防全表写入拦截，业务编码查重和业务写事务由 Facade 编排。

```java
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import com.joeableframework.mybatisplus.service.CrudService;
import com.joeableframework.mybatisplus.service.ICrudService;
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

interface ICatalogService extends ICrudService<CatalogItem> {
    String create(String name);

    boolean rename(String id, String name);

    PageResult<CatalogItem> listPage(PageQuery query);
}

@Service
class CatalogService extends CrudService<CatalogItemMapper, CatalogItem> implements ICatalogService {
    @Override
    @Transactional
    public String create(String name) {
        if (name == null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT);
        }
        var item = new CatalogItem();
        item.setName(name);
        if (!save(item)) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR);
        }
        return item.getId();
    }

    @Override
    @Transactional
    public boolean rename(String id, String name) {
        return getOptById(id).map(item -> {
            if (name == null) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT);
            }
            return updateFieldsById(item, fields -> fields.set(CatalogItem::getName, name));
        }).orElse(false);
    }

    @Override
    public PageResult<CatalogItem> listPage(PageQuery query) {
        Integer pageNumber = query.getPage();
        Integer pageSize = query.getPageSize();
        if (pageNumber == null || pageNumber < 1 || pageSize == null || pageSize < 1) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT);
        }
        return listPage(query, Wrappers.<CatalogItem>lambdaQuery().orderByAsc(CatalogItem::getId));
    }
}
```

控制器可用 `R.ok(catalogService.listPage(query))` 返回分页结果，记录和总数分别位于 `data.items` 和 `data.total`。

Starter 默认使用 `IdType.ASSIGN_UUID` 为 `String` 主键分配 UUID，实体只需用 `@TableId(value = "id")` 声明实际列名。`deleted` 按 `0` 有效、`1` 已删除处理。自定义 Mapper SQL 需要显式写出逻辑删除条件。自增主键表可声明 `@TableId(value = "id", type = IdType.AUTO)`。

实体更新默认使用 `ALWAYS`。按主键更新、带实体的条件更新、批量实体更新和保存或更新的更新分支都接收完整的业务状态，普通可更新字段的 `null` 会写入 SQL `NULL`。局部更新使用 `LambdaUpdateWrapper.set(...)` 指定业务列，`.set(字段, null)` 表示清空。

对 `CrudEntity` 的单行局部更新，业务 Service 使用受保护的 `updateFieldsById(source, fields -> fields.set(...))`。纯 Wrapper 按映射主键和旧版本匹配，在同一条 SQL 中写入业务列、通过 `setIncrBy` 递增版本并刷新更新时间。有会话用户时同步写入更新人。Mapper 按逻辑删除配置筛选有效记录。旧版本为空或不匹配时更新零行，返回 `false`。命中后将递增后的版本回写原实体。

升级 Starter 时，已有的稀疏实体更新应与默认策略一起迁移。需要分阶段切换的应用可在 YAML 显式设置 `mybatis-plus.global-config.db-config.update-strategy` 为 `NOT_NULL`。

默认 `AuditMetaObjectHandler` 为 `CrudEntity` 填充审计时间和新增初值。新增时，空的 `createTime` 和 `updateTime` 使用同一时刻，空的 `version` 和 `deleted` 分别填 `0L` 和 `0`，已有值保留。带实体更新由 `@Version` 校验旧版本，审计处理器刷新 `updateTime`。创建字段使用 `NEVER`，`version` 和 `update_id` 的实体更新策略为 `NOT_NULL`。

同时引入 Security 时，默认通过 `LoginUserIdProvider` 获取已登录用户的 `sysUserId`。新增时填入空的 `create_id`，服务端已赋值的创建人会保留，创建请求 DTO 省略该字段。生成的 `INSERT` 会包含 `create_id`，未赋值时写入 `NULL`。依赖数据库列默认值的表需核对该行为。

通过 `updateById(entity)` 或 `update(entity, wrapper)` 更新时，已登录用户的 `sysUserId` 会写入 `update_id`。无登录用户时，使用实体中已有的 `updateId`。实体未赋值时，保留数据库中的更新人。直接使用纯 Wrapper 或自定义 SQL 的业务入口须显式处理所需审计、版本和逻辑删除语义。

应用声明自己的 `MetaObjectHandler` Bean 后，由该处理器接管填充。生成的 `CrudEntity` 插入语句包含 `version` 和 `deleted`，自定义处理器同样负责填充空的新增初值。

应用可以用 `mybatis-plus.global-config` 下的属性覆盖默认值，也可以声明自己的 `MybatisPlusInterceptor` 来定制插件链。开发时按 Mapper 包设置 `logging.level` 为 `DEBUG` 查看 SQL。

## SQL 表名与列引用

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
