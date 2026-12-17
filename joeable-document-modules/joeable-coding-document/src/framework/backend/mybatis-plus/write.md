# 数据写入与并发控制

保存完整资料与修改单个状态的差别，在于哪些列应随请求一起写入。先确定空值是清空字段还是保持原值，再选择方法。

## 选择更新方式

| 业务意图 | 推荐调用 |
| --- | --- |
| 新增并取得主键 | `save`，读取实体上回填的主键 |
| 保存完整资料 | 加载实体，合并允许编辑的字段，再调用 `updateById` |
| 切换状态或修改一个字段 | `updateFieldsById` |
| 清空指定字段 | 在局部更新中显式 `set(字段, null)` |
| 删除业务记录 | `deleteById`，核对返回值 |

## 完整更新

实体更新默认使用 `ALWAYS`。按主键更新、带实体的条件更新、批量实体更新和保存或更新的更新分支都接收完整的业务状态，普通可更新字段的 `null` 会写入 SQL `NULL`。局部更新使用 `LambdaUpdateWrapper.set(...)` 指定业务列，`.set(字段, null)` 表示清空。

下面摘取用户资料写入的核心步骤。完整的权限检查、事务与缓存事件见 [SysUserFacade](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/facade/impl/SysUserFacade.java)。

```java
SysUser user = sysUserService.getOptById(param.getSysUserId()).orElse(null);
if (user == null) {
    return R.fail(ResultCode.RESOURCE_NOT_FOUND);
}
sysUserConvert.toEntity(param, user);
if (!sysUserService.updateById(user)) {
    return R.fail(ResultCode.VERSION_CONFLICT);
}
return R.ok(user.getSysUserId());
```

转换器只合并允许修改的字段。使用只设置了主键和姓名的实体直接调用完整更新，可能清空其他允许更新的列。字段上的 `updateStrategy` 可以覆盖全局策略。若应用显式将 `mybatis-plus.global-config.db-config.update-strategy` 设为 `NOT_NULL`，实体更新将跳过普通空值字段。需要清空某列时，使用局部更新显式写入 `null`。

## 局部更新

继承 `CrudService` 的业务 Service 可调用受保护的 `updateFieldsById`。例如只修改用户的启用状态。

```java
@Override
public boolean updateEnabledById(SysUser sysUser, Boolean enabled) {
    return updateFieldsById(sysUser, fields -> fields.set(SysUser::getEnabled, enabled));
}
```

回调至少设置一个待写字段，不附加实体或查询条件。框架根据映射主键、原版本和逻辑删除状态匹配记录，在同一条 SQL 中写入业务列、通过 `setIncrBy` 递增版本并刷新更新时间。有会话用户时写入修改人。成功后回写实体版本，业务列值需要时重新读取。

## 乐观锁

假设两个请求都读取了版本为 `3` 的同一行。

| 时点 | 请求 A | 请求 B |
| --- | --- | --- |
| 读取 | 版本 3 | 版本 3 |
| 首次保存 | 匹配版本 3，更新为 4 | 尚未提交 |
| 再次保存 | 已完成 | 版本 3 已不匹配，更新零行 |

局部更新未命中返回 `false`，传入实体的版本保持不变。业务层应区分记录不存在、版本冲突和数据库锁竞争。若确认是版本冲突，返回 `4103` 并提示重新读取。数据库锁竞争使用 `4109`。

`version` 为空时，`updateFieldsById` 的等值条件不会命中。MyBatis-Plus 的实体更新可能跳过乐观锁。新增时须正确填充初值。

## 审计字段

默认 `AuditMetaObjectHandler` 为 `CrudEntity` 填充审计时间和新增初值。新增时，空的 `createTime` 和 `updateTime` 使用同一时刻，空的 `version` 和 `deleted` 分别填 `0L` 和 `0`，已有值保留。带实体更新由 `@Version` 校验读取时的版本号，审计处理器刷新 `updateTime`。创建字段使用 `NEVER`，`version` 和 `update_id` 的实体更新策略为 `NOT_NULL`。

同时引入 Security 时，默认通过 `LoginUserIdProvider` 获取已登录用户的 `sysUserId`。新增时填入空的 `create_id`，服务端已赋值的创建人会保留，创建请求 DTO 省略该字段。生成的 `INSERT` 会包含 `create_id`，未赋值时写入 `NULL`。依赖数据库列默认值的表需核对该行为。

通过 `updateById(entity)` 或 `update(entity, wrapper)` 更新时，已登录用户的 `sysUserId` 会写入 `update_id`。无登录用户时，使用实体中已有的 `updateId`。实体未赋值时，保留数据库中的更新人。直接使用纯 Wrapper 或自定义 SQL 的业务入口须显式处理所需审计、版本和逻辑删除语义。

应用声明自己的 `MetaObjectHandler` Bean 后，由该处理器接管填充。生成的 `CrudEntity` 插入语句包含 `version` 和 `deleted`，自定义处理器同样负责填充空的新增初值。

## 逻辑删除

默认逻辑删除字段为 `deleted`，有效值为 `0`。单条、批量和按条件逻辑删除均写入 SQL `NULL`。自定义 Mapper SQL 查询有效记录时显式加 `deleted = 0`，只查删除记录用 `deleted IS NULL`。可复用的必填业务键与 `deleted` 建联合唯一索引后，删除历史不占用有效键。

例如商品编码与 `deleted` 组成联合唯一索引时，停用仍占用编码，逻辑删除后允许重新创建。将删除值改为 `1` 会使同一编码的多条已删除记录相互冲突。Admin 表的实际约束见[数据模型](../../../admin/architecture/data-model.md)。

应用可在 `mybatis-plus.global-config.db-config` 中显式覆盖以下默认值。YAML 中的 `'NULL'` 需要保留引号，避免被解析为空配置。覆盖时同步核对列定义、新增填充、自定义 SQL 和唯一索引。

```yaml
mybatis-plus:
  global-config:
    db-config:
      logic-delete-field: deleted
      logic-not-delete-value: 0
      logic-delete-value: 'NULL'
```

## 写入方法速查

| 方法 | 返回值与行为 |
| --- | --- |
| `save(T entity)` | 返回新增是否成功。生成的主键回填到传入实体。 |
| `saveOrUpdate(T entity)` | 按主键查询结果决定新增或更新，返回原生写入结果。 |
| `updateById(T entity)` | 按主键覆盖完整实体的可更新字段，使用实体版本。更新零行返回 `false`。 |
| `update(T entity, Wrapper<T> condition)` | 使用完整实体的可更新字段，Wrapper 指定匹配范围。沿用实体版本和审计填充，更新零行返回 `false`。 |
| `update(Wrapper<T> condition)` | 按 Wrapper 显式指定的条件和列更新，更新零行返回 `false`。 |
| `deleteById(Serializable id)` | 返回删除是否成功，按实体的逻辑删除配置执行。删除零行返回 `false`。 |
| `deleteByIds(Collection<? extends Serializable> ids)` | 按 ID 批量删除，沿用逻辑删除和审计填充。空集合或删除零行返回 `false`，至少删除一行返回 `true`。 |
| `delete(Wrapper<T> condition)` | 委托原生条件删除。`CrudEntity` 的逻辑删除 SQL 写入删除标志，至少删除一行返回 `true`。 |

业务 Service 构造 Wrapper，并通过 `set` 显式写入需要清空的字段。条件写入沿用 Starter 默认的防全表写入拦截，业务编码查重和业务写事务由 Facade 编排。

需要查看实际 SQL 时，将目标 Mapper 包的 `logging.level` 设为 `DEBUG`，检查更新条件、写入列和影响行数。
