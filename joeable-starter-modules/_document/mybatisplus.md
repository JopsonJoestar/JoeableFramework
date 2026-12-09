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

    @Transactional
    public boolean rename(String id, String name) {
        var item = getById(id);
        if (item == null) {
            return false;
        }
        if (name == null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT);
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
