# 数据库编码规范

## 强制

### 数据库、表和字段命名

库名、表名和字段名统一小写。表名和字段名以字母开头，可以包含数字和下划线，禁止下划线分隔的纯数字段。表名使用单数，并沿用所属模块的表名前缀。避开目标 MySQL 版本的保留字，例如 `DESC`、`RANGE`、`MATCH`、`DELAYED`。已交付的列名变更按兼容迁移处理。

**正例**　表名 `catalog_item`，字段名 `create_time`、`level3_name`。

**反例**　表名 `CatalogItem`，字段名 `level_3_name`。

### 主键与索引

使用 `PRIMARY KEY` 声明主键，MySQL 主键索引名固定为 `PRIMARY`。普通索引命名为 `idx_<表名>_<字段或用途>`。索引按实际筛选、关联和排序设计。

**正例**　`catalog_item` 使用 `PRIMARY KEY (id)` 和普通索引 `KEY idx_catalog_item_create_time (create_time)`。

### 必填与业务唯一性

- **必填由应用校验。** 新建表仅主键列声明 `NOT NULL`，其余列允许 `NULL`。应用在写入前校验业务必填字段。`version` 和 `deleted` 的数据库默认值为 `0`，新增时按「审计、版本与逻辑删除」的规则填充。
- **业务唯一性由应用保证。** 表使用主键索引和普通索引，禁止新增唯一索引及 `UNIQUE` 约束。应用按业务范围查重。允许复用的业务键只查未删除记录，永久占用的业务键也查逻辑删除记录。
- **并发查重与写入须串行。** 同一业务键的查重和写入在所有写入实例之间串行执行，直到事务完成。

**正例**　`catalog_item` 的商品编码 `item_code` 可在逻辑删除后复用。应用按 `item_code` 和 `deleted = 0` 查重，使用普通联合索引 `KEY idx_catalog_item_item_code_deleted (item_code, deleted)` 支持查询。

已交付表的约束变更按兼容迁移处理。

### 布尔与精确数值

布尔字段使用 `BIT(1)`。金额、重量和精确计量数量使用 `DECIMAL(p,s)`，按业务值域选择总位数和小数位数。非负小数可用 `CHECK (列名 >= 0)`，依赖该约束时确认目标 MySQL 版本会执行约束。无符号整数按业务值域选择，核对 Java 属性能完整承载取值，关联列的类型和符号属性保持一致。

### 字符与长文本

业务长度固定且尾随空格无业务意义时，使用 `CHAR(n)`，例如 `catalog_item.id CHAR(32)`。新业务字段的 `VARCHAR` 声明长度最多 5000 字符，同时核对字符集、整行字节数和索引限制。普通文本超过 5000 字符时使用合适的 `TEXT` 系列类型。高频读取的主表可按访问需求将长文本放入以主键关联的一对一扩展表。专用报文和日志表按自身读写职责选择存储类型。

### 审计、版本与逻辑删除

基础持久化实体使用 `BaseEntity`。同时需要审计、乐观锁和逻辑删除的实体使用 `CrudEntity`。审计身份由服务端提供，默认自动填充按 `AuditMetaObjectHandler` 的插入和更新契约执行。仅用 Wrapper 更新或使用自定义 SQL 时，按[更新字段与并发控制](#更新字段与并发控制)处理审计字段和有效记录条件。

`CrudEntity` 的 `version` 和 `deleted` 声明 `FieldFill.INSERT`。`AuditMetaObjectHandler.insertFill` 在字段为空时分别填充 `0L` 和 `0`，保留服务端已显式设置的值。Facade 和 Service 的新增方法将基础字段的初值交给该处理器。更新时由乐观锁处理版本匹配和递增，删除时由逻辑删除机制写入删除标记。应用自定义 `MetaObjectHandler` 并接管填充时，同样负责这两个字段的新增初值。

| 字段 | 类型 | 定义与写入规则 |
| --- | --- | --- |
| `create_id` | `CHAR(32)` | 插入时保留服务端已设置的值。缺省时从当前可识别的操作者填入，后续保持原值。 |
| `create_time` | `DATETIME(3)` | 插入时补缺省值，后续保持原值。 |
| `update_id` | `CHAR(32)` | 插入时可以为空。带实体更新时优先使用当前操作者，其次使用实体中已设置的值，均缺省时保留库中原值。 |
| `update_time` | `DATETIME(3)` | 插入时补缺省值，与同次自动填充的 `create_time` 使用同一时刻。带实体更新时刷新。 |
| `version` | `BIGINT DEFAULT 0` | Java 使用 `Long`。执行乐观锁更新时匹配旧版本并递增。 |
| `deleted` | `BIT(1) DEFAULT b'0'` | `0` 表示有效，`1` 表示已删除。`CrudEntity` 以 `Integer` 映射 `0` 和 `1`。 |

### 更新字段与并发控制

| 更新方式 | 规约 |
| --- | --- |
| `updateById(entity)` | 按主键更新。更新专用字段时，构造只包含主键、待写字段和所需旧版本的实体。默认 `NOT_NULL` 策略跳过普通字段的 `null`，将 `false` 和空字符串按值写入。 |
| `update(entity, wrapper)` | Service 在 Wrapper 中明确主键或业务范围，并用 `.set(...)` 写入允许编辑的字段。需要清空时显式写入 `NULL`。同一列只由一处赋值，每次乐观锁更新使用新的 Wrapper。 |
| `update(wrapper)` | Service 显式设置写入范围、更新列和所需审计字段。需要 Starter 自动填充或乐观锁时，使用带实体的更新入口。 |

- 需要乐观锁时，更新实体携带服务端读取的有效旧版本，由 Starter 匹配并递增。带实体的内置更新沿用审计填充和逻辑删除规则。自定义 SQL 显式处理所需的审计、版本和有效记录条件。
- 批量布尔结果可能在部分匹配时返回 `true`。需要逐条判断时使用 `updateBatchResultsById`，每组明细中的 `getParameterObjects()` 与 `getUpdateCounts()` 按顺序对应。`0` 表示该条未命中，`Statement.SUCCESS_NO_INFO` 表示驱动确认执行但未提供影响行数。要求整批成功时，由 Facade 在同一事务内检查明细并在发现失败时回滚。

### 持久化映射显式声明表名和列名

使用 `@TableName(value = "实际表名")` 指定表名，使用 `@TableId(value = "实际主键列")` 指定主键。每个普通持久化字段都使用 `@TableField(value = "实际列名")`，包括名称与 Java 属性名相同的列、审计字段、版本字段和逻辑删除字段。非持久化字段使用 `@TableField(exist = false)`。在映射注解上保留各字段所需的填充和更新策略。

使用标准 UUID 的单主键只在 `@TableId` 声明实际列名，由 MyBatis-Plus Starter 统一配置 `IdType.ASSIGN_UUID`。Java 属性使用 `String`，数据库列使用 `CHAR(32)`。数据库自增主键显式声明 `@TableId(value = "实际主键列", type = IdType.AUTO)`。

**正例**　`@TableId(value = "sys_user_id")`。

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

- MyBatis-Plus 模块的单表 CRUD、筛选、排序、分页、条件更新和按主键加锁，由对应 Service 复用现有 `BaseMapper` 和 Lambda Wrapper。多表关联、聚合、复杂动态查询或批量合并等原生能力不适用的语句写入 Mapper XML，值使用 `#{...}` 绑定。
- JDBC 模块使用参数化 SQL。禁止在 Java 中手工拼接动态查询值和外部 SQL 片段。
- 简单行锁可在 Wrapper 使用固定的 `FOR UPDATE`。锁查询必须在业务事务内访问数据库，使用 MyBatis 时核对一级缓存行为。

**反例**　仅因需要 `FOR UPDATE`，就把按主键读取单行的查询改写成 Mapper XML。

## 推荐

### 体现应用和业务用途

库名尽量与应用名一致，例如 `catalog`。表名用业务名和用途表达含义，并保留所属模块的前缀。

### 控制关联查询范围

关联查询默认最多三张表，包含主表。确需超过三张时，说明业务理由，并核对连接索引、执行计划、结果粒度和分页。两表关联也需核对连接列的类型、长度或精度、符号属性、字符集和排序规则。

**正例**　查询商品及其分类时，用 `catalog_item.category_id = catalog_category.id` 关联两张表。`category_id` 是商品的分类 ID，`id` 是分类主键。

### 控制 IN 集合规模

`IN` 集合先去重，按查询契约处理空集合，单次建议不超过 1000 个元素。超量时按用例分批或调整查询设计，保留原有筛选、全局排序、分页和总数语义。
