# 数据库编码规范

## 强制

### 数据库、表和字段命名

库名、表名和字段名统一小写。表名和字段名以字母开头，可以包含数字和下划线，禁止下划线分隔的纯数字段。表名使用单数，并沿用所属模块的表名前缀。避开目标 MySQL 版本的保留字，例如 `DESC`、`RANGE`、`MATCH`、`DELAYED`。已交付的列名变更按兼容迁移处理。 [标识符大小写](https://dev.mysql.com/doc/refman/8.4/en/identifier-case-sensitivity.html) · [MySQL 保留字](https://dev.mysql.com/doc/refman/8.4/en/keywords.html)

**正例**　表名 `catalog_item`，字段名 `create_time`、`level3_name`。

**反例**　表名 `CatalogItem`，字段名 `level_3_name`。

### 主键与索引

使用 `PRIMARY KEY` 声明主键，MySQL 主键索引名固定为 `PRIMARY`。普通索引命名为 `idx_<表名>_<字段或用途>`。索引按实际筛选、关联和排序设计。 [MySQL 建表与索引](https://dev.mysql.com/doc/refman/8.4/en/create-table.html)

**正例**　`catalog_item` 使用 `PRIMARY KEY (id)` 和普通索引 `KEY idx_catalog_item_create_time (create_time)`。

### 必填与业务唯一性

- **必填由应用校验。** 新建表仅主键列声明 `NOT NULL`，其余列允许 `NULL`。应用在写入前校验业务必填字段。`version` 和 `deleted` 保留默认值 `0`，由应用保障写入有效值。
- **业务唯一性由应用保证。** 表使用主键索引和普通索引，禁止新增唯一索引及 `UNIQUE` 约束。应用按业务范围查重。允许复用的业务键只查未删除记录，永久占用的业务键也查逻辑删除记录。
- **并发查重与写入须串行。** 同一业务键的查重和写入在所有写入实例之间串行执行，直到事务完成。

**正例**　`catalog_item` 的商品编码 `item_code` 可在逻辑删除后复用。应用按 `item_code` 和 `deleted = 0` 查重，使用普通联合索引 `KEY idx_catalog_item_item_code_deleted (item_code, deleted)` 支持查询。

已交付表的约束变更按兼容迁移处理。

### 布尔与精确数值

布尔字段使用 `BIT(1)`。金额、重量和精确计量数量使用 `DECIMAL(p,s)`，按业务值域选择总位数和小数位数。非负小数可用 `CHECK (列名 >= 0)`，依赖该约束时确认目标 MySQL 版本会执行约束。无符号整数按业务值域选择，核对 Java 属性能完整承载取值，关联列的类型和符号属性保持一致。 [数值类型](https://dev.mysql.com/doc/refman/8.4/en/numeric-type-syntax.html) · [定点类型](https://dev.mysql.com/doc/refman/8.4/en/fixed-point-types.html) · [CHECK 约束](https://dev.mysql.com/doc/refman/8.0/en/create-table-check-constraints.html)

### 字符与长文本

业务长度固定且尾随空格无业务意义时，使用 `CHAR(n)`，例如 `catalog_item.id CHAR(32)`。新业务字段的 `VARCHAR` 声明长度最多 5000 字符，同时核对字符集、整行字节数和索引限制。普通文本超过 5000 字符时使用合适的 `TEXT` 系列类型。高频读取的主表可按访问需求将长文本放入以主键关联的一对一扩展表。专用报文和日志表按自身读写职责选择存储类型。 [字符类型](https://dev.mysql.com/doc/refman/8.4/en/char.html)

### 审计、版本与逻辑删除

基础持久化实体使用 `BaseEntity`。同时需要审计、乐观锁和逻辑删除的实体使用 `CrudEntity`。审计身份由服务端提供，默认自动填充按 `AuditMetaObjectHandler` 的插入和更新契约执行。仅用 Wrapper 更新或使用自定义 SQL 时，按业务需要显式设置相应审计字段和逻辑删除条件。

| 字段 | 类型 | 定义与写入规则 |
| --- | --- | --- |
| `create_id` | `CHAR(32)` | 插入时保留服务端已设置的值。缺省时从当前可识别的操作者填入，后续保持原值。 |
| `create_time` | `DATETIME(3)` | 插入时补缺省值，后续保持原值。 |
| `update_id` | `CHAR(32)` | 插入时可以为空。带实体更新时优先使用当前操作者，其次使用实体中已设置的值，均缺省时保留库中原值。 |
| `update_time` | `DATETIME(3)` | 插入时补缺省值，与同次自动填充的 `create_time` 使用同一时刻。带实体更新时刷新。 |
| `version` | `BIGINT DEFAULT 0` | Java 使用 `Long`。执行乐观锁更新时匹配旧版本并递增。 |
| `deleted` | `BIT(1) DEFAULT b'0'` | `0` 表示有效，`1` 表示已删除。`CrudEntity` 以 `Integer` 映射 `0` 和 `1`。 |

### 持久化映射显式声明表名和列名

使用 `@TableName(value = "实际表名")` 指定表名，使用 `@TableId(value = "实际主键列")` 指定主键。每个普通持久化字段都使用 `@TableField(value = "实际列名")`，包括名称与 Java 属性名相同的列、审计字段、版本字段和逻辑删除字段。非持久化字段使用 `@TableField(exist = false)`。在映射注解上保留各字段所需的填充和更新策略。

**正例**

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
```

**反例**

```java
@TableField("update_id")
private String updateId;

private LocalDateTime updateTime;
```

### 简单单表操作使用 Mapper，复杂 SQL 使用 XML

- MyBatis-Plus 模块的单表 CRUD、筛选、排序、分页、条件更新和按主键加锁，由对应 Service 复用现有 `BaseMapper` 和 Lambda Wrapper。多表关联、聚合、复杂动态查询或批量合并等原生能力不适用的语句写入 Mapper XML，值使用 `#{...}` 绑定。 [MyBatis 参数绑定](https://mybatis.org/mybatis-3/sqlmap-xml.html#parameters)
- JDBC 模块使用参数化 SQL。禁止在 Java 中手工拼接动态查询值和外部 SQL 片段。
- 简单行锁可在 Wrapper 使用固定的 `FOR UPDATE`。锁查询必须在业务事务内访问数据库，使用 MyBatis 时核对一级缓存行为。 [MySQL 锁定读](https://dev.mysql.com/doc/refman/8.4/en/innodb-locking-reads.html) · [MyBatis 本地缓存](https://mybatis.org/mybatis-3/java-api.html#local-cache)

**反例**　仅因需要 `FOR UPDATE`，就把按主键读取单行的查询改写成 Mapper XML。

## 推荐

### 体现应用和业务用途

库名尽量与应用名一致，例如 `catalog`。表名用业务名和用途表达含义，并保留所属模块的前缀。

### 控制关联查询范围

关联查询默认最多三张表，包含主表。确需超过三张时，说明业务理由，并核对连接索引、执行计划、结果粒度和分页。两表关联也需核对连接列的类型、长度或精度、符号属性、字符集和排序规则。

**正例**　查询商品及其分类时，用 `catalog_item.category_id = catalog_category.id` 关联两张表。`category_id` 是商品的分类 ID，`id` 是分类主键。

### 控制 IN 集合规模

`IN` 集合先去重，按查询契约处理空集合，单次建议不超过 1000 个元素。超量时按用例分批或调整查询设计，保留原有筛选、全局排序、分页和总数语义。
