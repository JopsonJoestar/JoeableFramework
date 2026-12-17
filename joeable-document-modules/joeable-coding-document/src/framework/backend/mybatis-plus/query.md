# 条件查询与分页

设计列表查询时，先确定筛选条件和显示顺序。将条件和排序放在表级 Service 中，可以让列表与计数使用同一套筛选规则。

## 查询商品目录

沿用[商品目录](./index.md#建立商品目录)的实体，在 `CatalogService` 中按名称筛选，并用主键保证稳定排序。入口通过 `@Valid` 检查分页参数。

```java
public PageResult<CatalogItem> findPage(PageQuery query, String name) {
    var condition = Wrappers.<CatalogItem>lambdaQuery()
            .like(StringUtils.hasText(name), CatalogItem::getName, name)
            .orderByAsc(CatalogItem::getId);
    return listPage(query, condition);
}
```

这里的 `StringUtils` 来自 `org.springframework.util`。`name` 为空白时省略该条件。应用把 `findPage` 声明到服务接口后，可调用 `R.ok(catalogService.findPage(query, name))` 返回[分页响应](../core/index.md#分页查询)。单独调用 Service 时也要确保页码与每页条数均为正整数。

## 选择查询方法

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

唯一业务键查询使用 `getOneOpt(condition)`。若匹配多条需要暴露数据异常，避免通过取首条掩盖重复记录。只需判断是否存在时使用 `exists`。

## 联表与计数

默认分页器在自动计数时保留关联表，使一对多分页的总数与列表查询的结果行数一致。应用自建分页器时，可在相应的分页查询中调用 `page.setOptimizeJoinOfCountSql(false)`。

一对多查询应先确定分页单位。按明细行分页可以直接使用联表结果。按主记录分页时，可先分页取主键，再按当前页主键批量加载明细，避免同一主记录跨页。可对照 [Admin 文件管理](../../../admin/basedata/sys-file.md)查看批量加载上传人的做法。

使用数据权限时还应检查[支持的查询结构](../data-scope/index.md#查询边界)。自定义 SQL 要显式处理逻辑删除条件。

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
