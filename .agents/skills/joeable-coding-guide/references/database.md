# 数据库与持久化

## 强制

### 表级继承与映射

按[业务分层](backend.md#业务分层)确定主表，先找该表已有的实体、Mapper 和 Service。使用 Joeable 的 MyBatis-Plus 基类，`T` 为实体，`M` 为所属表的 Mapper。

| 表的能力 | 实体 | Mapper | Service 接口 | Service 实现 |
| --- | --- | --- | --- | --- |
| 基础表 | `BaseEntity` | `BaseMapper<T>` | 按业务声明 | `BaseService<M, T>` |
| 审计、乐观锁和逻辑删除 | `CrudEntity` | `CrudMapper<T>` | `ICrudService<T>` | `CrudService<M, T>` |

- 查询投影只作为返回类型。Mapper 和 Service 的实体泛型始终使用主表实体。项目 `CrudMapper` 已继承项目 `BaseMapper`。接入示例见 [MyBatis-Plus](../../../../joeable-document-modules/joeable-coding-document/src/framework/backend/mybatis-plus/index.md)。
- 用 `@TableName(value = "表名")`、`@TableId(value = "主键列")`、`@TableField(value = "列名")` 显式映射表和列，包括同名列、审计字段、版本和删除标记。保留填充及更新策略。非持久化属性用 `@TableField(exist = false)`。
- 标准 UUID 单主键用 Java `String` 和 `CHAR(32)`，只声明主键列名，由 Starter 统一配置 `IdType.ASSIGN_UUID`。数据库自增主键显式使用 `type = IdType.AUTO`。

### 表结构

- 首个实际项目交付前，直接在所属模块的 `_database/` 下维护全量建表 SQL 和必要的初始化数据，默认不按版本或开发批次新增升级 SQL。
- 已有开发库与全量定义不一致时，先核对差异和数据影响，单独评估处理方式。不得在已有库重放全量脚本或擅自清库、删卷重建。
- 已交付项目需要保留数据升级时，按实际来源版本设计兼容迁移，覆盖表或列改名、约束调整等变更。
- 库、表、列名小写，以字母开头，单词用下划线分隔。允许字母后跟数字，如 `level3_name`，禁止独立的纯数字段，如 `level_3_name`。表名用单数，沿用模块前缀，避开目标 MySQL 版本的保留字。
- 新表仅主键声明 `NOT NULL`，其余列允许 `NULL`，业务必填由应用在写入前校验。主键声明 `PRIMARY KEY`。
- 布尔字段用 `BIT(1)`，精确数值用 `DECIMAL(p,s)`。按值域选择精度和符号，确保 Java 类型能完整承载。依赖 `CHECK` 约束时，确认目标 MySQL 版本会执行该约束。关联列的类型和符号属性保持一致。
- 长度固定且尾随空格无业务意义时用 `CHAR(n)`。新业务列的 `VARCHAR` 最多 5000 字符，同时核对字符集、行大小和索引限制。更长的普通文本选择适合的 `TEXT` 类型，报文和日志按存储用途设计。若将长文本拆到扩展表，扩展表与主表通过主键一对一关联。

### 索引与逻辑删除

按业务键的唯一范围选用索引。复合业务键应包含限定范围的全部列，列的排序规则须与业务查重一致。

| 业务要求 | 索引设计 |
| --- | --- |
| 按条件筛选、关联或排序 | 普通索引 `idx_<表名>_<字段或用途>` |
| 业务键永久占用，删除后不可复用 | 唯一索引 `uk_<业务键>`，仅包含业务键，覆盖全部历史记录 |
| 业务键仅在未删除记录中唯一，删除后可复用 | 使用 `0/NULL` 时建联合唯一索引 `uk_<业务键>_deleted`，列为业务键和 `deleted` |
| 单表索引无法表达唯一范围 | 由应用按实际范围查重，按[查重与查询](#查重与查询)处理并发 |

- MySQL 允许唯一索引中存在多个含 `NULL` 的键。应用写入有效记录前须校验必填业务键的每一列均非空，并确保 `deleted = 0`，避免绕过唯一约束。
- 逻辑删除固定写 `1` 时，禁止直接对可复用业务键和 `deleted` 建联合唯一索引。同一业务键重建后再次删除会与历史记录冲突。已有 `0/1` 表可用[函数唯一索引](#可复用账号的唯一索引)兼容历史记录。
- 存量表新增约束前，按目标索引核对重复数据、空值和历史 `deleted = 1` 记录。核对唯一冲突的业务处理，结合事务内的其他操作评估是否仍需串行，按[真实集成验收](test.md#真实集成验收)在本地 Docker 验证并发新增和多次删除重建。

### 查重与查询

- 保留应用层查重并返回明确的业务提示。可复用的业务键只查未删除记录，永久占用的键包含逻辑删除记录。普通查重无法排除并发写入冲突。
- 业务要求并发唯一且单表能表达时，优先用唯一索引保证。业务明确采用应用层并发控制的例外见 [Admin 业务键的唯一范围](#admin-业务键的唯一范围)。只转换当前写入预期的业务索引冲突，主键重复、未知索引和其他数据库异常沿用统一异常处理。按[事务与回滚](#事务与回滚)处理已写入的数据。
- 单表索引无法表达且要求并发唯一时，按业务键设计覆盖所有写入实例的串行方案，范围包含查重、写入直至事务完成。已有的并发约定以对应业务文档为准。
- 单表 CRUD、筛选、排序、分页和条件更新复用表级 Mapper 和 Lambda Wrapper。联表查询写在主表 Mapper XML 中，聚合、复杂动态查询和批量合并等现有能力无法直接表达的 SQL 也放入 XML。值用 `#{...}` 绑定，JDBC 使用参数化 SQL，禁止拼接外部值或 SQL 片段。

按实际需要的结果选择方法。项目 [CrudService](../../../../joeable-starter-modules/joeable-starter-mybatis-plus/src/main/java/com/joeableframework/mybatisplus/service/CrudService.java) 已覆盖查询范围、逻辑删除和返回值约定时，必须优先使用下列入口。写入范围见[更新字段与并发控制](#更新字段与并发控制)。

| 实际需求 | 强制优先使用 | 禁止的重复实现 |
| --- | --- | --- |
| 按主键查单条 | `getOptById` | 手写主键条件查列表后取首条 |
| 按条件查询预期唯一的记录 | `getOneOpt` | 用 `list`、`LIMIT 2` 和数量判断自行处理唯一性 |
| 只判断记录是否存在 | `exists` | 读取实体或列表后判空，或用 `count > 0` |
| 只查询记录数 | `count` | 加载完整列表后调用 `size()` |
| 按主键批量查询 | `listByIds` | 为返回空列表而重复判断 `null` 或空集合 |
| 按主键保存完整实体 | `updateById` | 新增只转调该方法的更新入口 |
| 按主键局部更新单条 `CrudEntity` | 表级 Service 调用 `updateFieldsById` | 手工重复维护主键条件、版本和审计 |

- 约定结果唯一时，`getOneOpt(condition)` 无匹配返回 `Optional.empty()`，多条匹配抛出 `TooManyResultsException`。禁止取首条、返回空值或用 `getOneOpt(condition, false)` 掩盖重复数据。业务明确要求按排序取首条时，按约定排序取首条。
- 表级 Service 可以封装具体查询条件。复合业务键明确时，可用 `existsByLogicalKey`，由参数明确各组成字段，例如 `existsByLogicalKey(String sysUserId, String sysOrgId, String sysRoleId)`。
- `listByIds` 的空集合处理仅适用于按主键查询。用外键构造 `IN` 条件时，须按业务约定处理空集合，避免漏掉筛选条件。
- 业务已需要并取得同一范围的完整列表时，直接使用列表判断数量或是否为空，避免额外查询。

### 审计与新增

`CrudEntity` 的公共字段由基类映射。新增时由 `AuditMetaObjectHandler` 补齐缺省值，保留服务端已设置的值。Facade 和 Service 无需手工初始化版本和删除标记。自定义处理器接管填充时保持相同契约。

| 字段 | 类型 | 写入约定 |
| --- | --- | --- |
| `create_id`、`create_time` | `CHAR(32)`、`DATETIME(3)` | 创建人取可识别的当前用户，填充创建时间。创建后均用 `FieldStrategy.NEVER`。 |
| `update_id` | `CHAR(32)` | 实体更新优先取当前用户，其次用实体已有值，均缺省时保留原值。局部更新仅在有当前用户时写入。实体策略为 `FieldStrategy.NOT_NULL`。 |
| `update_time` | `DATETIME(3)` | 插入时与同次填充的创建时间一致，更新时刷新。 |
| `version` | `BIGINT DEFAULT 0` | Java `Long`，`FieldFill.INSERT` 填 `0L`，实体更新用 `@Version` 匹配旧版本并递增，更新策略为 `FieldStrategy.NOT_NULL`。 |
| `deleted` | `BIT(1) NULL DEFAULT b'0'` | Java `Integer`，`FieldFill.INSERT` 填 `0`。Starter 默认 `0` 有效，逻辑删除写入 SQL `NULL`。 |

### 更新字段与并发控制

Starter 默认 `ALWAYS`，应用的 `mybatis-plus.global-config.db-config.update-strategy` 显式配置优先。默认策略下普通可更新字段的 `null` 会写入 SQL `NULL`。创建后固定的字段以及普通查询不读取、仅由专用动作写入的字段使用 `FieldStrategy.NEVER`。

| 写入意图 | 选择 |
| --- | --- |
| 保存完整可更新状态 | 用服务端读取的完整实体和旧版本合并允许修改的字段，直接 `updateById(entity)`。批量实体更新、`saveOrUpdate` 的更新分支和 `update(entity, wrapper)` 同样需要完整状态，后者的 Wrapper 只限定更新范围。 |
| 修改 `CrudEntity` 单行指定列 | 表级 Service 调用 `updateFieldsById(source, fields -> fields.set(...))`。回调只给业务列赋值。通用入口按主键、旧版本及有效记录匹配，SQL 递增版本并维护审计，命中才回写来源实体的版本。 |
| 其他按列更新 | 用纯 Wrapper 指定更新范围和写入列。按需显式维护审计和版本。自定义 SQL 同时处理有效记录条件。 |

- 局部写入每列只赋值一次。省略列保留原值，`.set(字段, null)` 清空，`false` 和空字符串原样写入。
- 业务层不为版本重复判空或补零。`updateFieldsById` 在旧版本缺失或冲突时返回 `false`，按业务契约处理未命中。历史记录的版本为 `NULL` 时，实体 `updateById` 会跳过乐观锁。
- 批量更新的布尔结果不能证明逐条命中。需要逐条判断时用 `updateBatchResultsById`，按组对应 `getParameterObjects()` 和 `getUpdateCounts()`。`0` 表示未命中，`Statement.SUCCESS_NO_INFO` 表示执行成功但行数未知。要求整批成功时由 Facade 在同一事务中检查结果并在失败时回滚。
- 要求逐条写入成功时，必须核对每条结果。批量接口不能证明逐条成功时，保留逐条写入校验和事务回滚。例如 `deleteByIds` 至少删除一行就返回 `true`，不能据此认定所有目标均已删除。

### 事务与回滚

- 业务写事务由 Facade 确定边界，默认使用 `@Transactional`，沿用数据源的隔离级别。只有明确的读取可见性或并发一致性需求才调整隔离级别、加锁或重试。确需行锁时在事务内读取，核对 MyBatis 一级缓存行为。
- 查无记录、重复或状态不允许等预期分支，无需回滚时用 `Optional`、`boolean` 等结果表达，Facade 按契约返回，禁止用异常驱动普通业务分支。
- 需要撤销已写入数据时，让符合回滚规则的异常传播出事务边界。受检异常按需配置 `rollbackFor`。若捕获后需要返回失败且撤销写入，先用 `TransactionAspectSupport.currentTransactionStatus().setRollbackOnly()` 标记回滚。运行故障沿用统一异常处理。

## 推荐

- 可复用业务键推荐采用 Starter 默认的 `0/NULL`。应用可显式覆盖 `mybatis-plus.global-config.db-config` 下的 `logic-delete-field`、`logic-not-delete-value` 和 `logic-delete-value`。显式配置 `logic-delete-value: 'NULL'` 时保留 YAML 引号。变更默认值前核对列定义、新增填充、唯一索引及自定义 SQL。
- 库名体现应用用途。长文本影响主表高频读写时，可按访问需求拆到扩展表。
- 关联查询时按列类型核对长度或精度、字符集和排序规则。关联通常控制在三张表以内，包含主表。超过时结合业务需要检查连接索引、执行计划、每行代表的对象及分页结果。
- `IN` 集合先去重，按契约处理空集合，单次建议不超过 1000 项。分批查询要保持筛选、排序、分页和总数语义。

## 示例

- **选表**　`SysRights extends CrudEntity`，`SysRightsMapper extends CrudMapper<SysRights>`，`ISysRightsService extends ICrudService<SysRights>`，`SysRightsService extends CrudService<SysRightsMapper, SysRights> implements ISysRightsService`。四表查询按身份返回一行，见 [SysRightsMapper.xml](../../../../joeable-logical-modules/joeable-logical-admin/src/main/resources/mapper/rights/SysRightsMapper.xml)。
- **隔离级别**　[创建账号](../../../../joeable-document-modules/joeable-coding-document/src/admin/rights/sys-user.md#账号维护)和[手工创建字典](../../../../joeable-document-modules/joeable-coding-document/src/admin/basedata/sys-dict.md)使用默认 `@Transactional`，由唯一索引保证并发唯一。涉及层级分配、关联状态或多表一致性的事务保留必要的隔离级别和锁。[密码登录](../../../../joeable-document-modules/joeable-coding-document/src/admin/system/sys-login.md)遇到版本冲突后要在同一事务中重新读到已提交的新版本，使用 `READ_COMMITTED`。

### Admin 业务键的唯一范围

[Admin 建表脚本](../../../../joeable-logical-modules/joeable-logical-admin/_database/joeable-admin-schema.sql)使用下列 10 个业务唯一索引。`deleted = 0` 的记录参与查重，停用仍占用业务键。逻辑删除将 `deleted` 置为 `NULL`，允许复用业务键。普通维护遇到对应业务键冲突返回 `4102`，自动编码分配、并发授权和批量同步冲突返回 `4109`。资源导入遇到权限码冲突时按路径返回 `4124` 并整批回滚。

| 业务对象 | 唯一索引列（按建表顺序） | 查重范围 |
| --- | --- | --- |
| [用户账号](../../../../joeable-document-modules/joeable-coding-document/src/admin/rights/sys-user.md#账号维护) | `sys_user_code, deleted` | 未删除账号，含停用账号 |
| [角色编码](../../../../joeable-document-modules/joeable-coding-document/src/admin/rights/sys-role.md) | `sys_role_code, deleted` | 未删除角色 |
| [组织编码](../../../../joeable-document-modules/joeable-coding-document/src/admin/rights/sys-org.md) | `sys_org_code, deleted` | 未删除组织 |
| [用户权限身份](../../../../joeable-document-modules/joeable-coding-document/src/admin/rights/sys-rights.md) | `sys_user_id, sys_org_id, sys_role_id, deleted` | 未删除身份 |
| [额外组织](../../../../joeable-document-modules/joeable-coding-document/src/admin/rights/sys-rights.md) | `sys_rights_id, deleted, sys_org_id` | 同一身份的未删除关联 |
| [资源路由名称](../../../../joeable-document-modules/joeable-coding-document/src/admin/rights/sys-res.md) | `sys_app_id, route_name, deleted` | 同一应用内未删除资源的非空路由名称 |
| [资源权限码](../../../../joeable-document-modules/joeable-coding-document/src/admin/rights/sys-res.md) | `permission, deleted` | 同一 Website 所有资源树中未删除资源的非空权限码 |
| [角色授权](../../../../joeable-document-modules/joeable-coding-document/src/admin/rights/sys-role-auth.md) | `sys_role_id, deleted, sys_res_id` | 同一角色对同一资源未撤回的授权 |
| [字典编码](../../../../joeable-document-modules/joeable-coding-document/src/admin/basedata/sys-dict.md) | `sys_dict_code, deleted` | 未删除字典 |
| 字典项编码 | `sys_dict_id, sys_dict_item_code, deleted` | 同一字典的未删除明细 |

组织和角色按父级串行分配编码。计算同级历史最大序号时包含已删除记录，达到上限后才回填空号。

资源路由名称按 `sys_app_id` 和 `route_name` 精确查重，权限码跨应用查重。编辑时排除资源自身。无权限码的目录和菜单存 `NULL`。

[文件与分片](../../../../joeable-document-modules/joeable-coding-document/src/admin/basedata/sys-file.md)保留普通索引，不建业务唯一索引。`SysFileRecorder.save()` 使用 `SERIALIZABLE` 和锁定读，对未删除文件的 URL 和全部历史记录的上传 ID 查重。分片按上传会话和分片编号锁定后检查状态并处理重传。

### 可复用账号的唯一索引

同一账号只允许一条有效记录，删除后可反复重建。Admin 使用第一种索引。应用显式使用固定删除值 `1` 时可选第二种。

| 删除值 | MySQL 8.4 索引定义 |
| --- | --- |
| `NULL` | `UNIQUE KEY uk_sys_user_code_deleted (sys_user_code, deleted)` |
| `1` | `UNIQUE KEY uk_sys_user_code_deleted (sys_user_code, (IF(deleted = 0, 0, NULL)))` |

函数索引只在索引中把已删除记录映射为 `NULL`，表内仍保留 `0/1`。

### 唯一记录查询

**正例**　按账号查询普通用户资料，多条匹配由框架抛出异常。登录验密还需显式选择密码散列等认证字段。

```java
return getOneOpt(Wrappers.<SysUser>lambdaQuery()
        .eq(SysUser::getSysUserCode, sysUserCode));
```

**反例**　手工判断条数，把重复账号当作查无记录。

```java
List<SysUser> users = list(Wrappers.<SysUser>lambdaQuery()
        .eq(SysUser::getSysUserCode, sysUserCode)
        .last("LIMIT 2"));

return users.size() == 1
        ? Optional.of(users.getFirst())
        : Optional.empty();
```

### 存在性查询

**正例**　删除角色前，检查授权依赖只需判断授权记录是否存在。下级角色和关联身份另行检查。

```java
if (sysRoleAuthService.existsBySysRoleId(sysRoleId)) {
    return R.fail(ResultCode.RESOURCE_CONFLICT);
}
```

**反例**　为判断是否有授权而加载全部明细。

```java
if (!sysRoleAuthService.listBySysRoleId(sysRoleId).isEmpty()) {
    return R.fail(ResultCode.RESOURCE_CONFLICT);
}
```

### 完整更新与局部更新

**正例**　资料编辑先合并字段，再保存完整状态。`sys_user_pwd` 普通查询不读取，实体更新用 `NEVER` 保护。启停和密码重置分别通过局部更新指定要写的列。

```java
// Facade 已读取完整的可更新字段
sysUserConvert.toEntity(param, user);
boolean saved = sysUserService.updateById(user);
```

```java
// SysUserService.updateEnabledById
return updateFieldsById(user, fields -> fields.set(SysUser::getEnabled, enabled));
```

**反例**　只给实体设置主键、版本和启用状态就调用 `updateById`，会在默认策略下清空其他未赋值的普通可更新列。
