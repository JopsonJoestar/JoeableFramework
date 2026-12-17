# 批量数据操作

批量导入可以只关心整批是否执行成功，也可以核对每行影响的记录数。选择方法前，先确定业务是否允许部分记录未命中。

## 选择返回结果

| 目的 | 新增 | 按主键更新 | 按主键保存或更新 |
| --- | --- | --- | --- |
| 获取布尔结果 | `saveBatch` | `updateBatchById` | `saveOrUpdateBatch` |
| 检查逐条结果 | `saveBatchResults` | `updateBatchResultsById` | `saveOrUpdateBatchResults` |

批次大小控制一次交给执行器的记录数。若要求全部更新命中，使用明细结果，并在业务事务中核对返回值。

## 检查影响行数

以下片段位于带事务的业务方法中，`items` 为已校验、携带主键和版本的完整实体。

```java
var groups = catalogService.updateBatchResultsById(items, 200);
int matched = 0;
for (var group : groups) {
    for (int count : group.getUpdateCounts()) {
        if (count != 1) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "无法确认商品更新结果");
        }
        matched++;
    }
}
if (matched != items.size()) {
    throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "商品更新结果数量不符");
}
```

每组结果中的 `getParameterObjects()` 和 `getUpdateCounts()` 按顺序对应。`0` 表示该条写入未命中，`Statement.SUCCESS_NO_INFO` 表示驱动确认执行但未提供影响行数。批量方法使用 Spring 事务，数据库异常向上传递并触发回滚。需要整批成功时，Facade 在同一事务内检查明细，并在发现失败时抛出异常。 [MyBatis-Plus 批量结果](https://baomidou.com/guides/batch-operation/#返回值说明)

上例要求每个输入恰好更新一行，驱动无法确认行数时也会回滚。若驱动返回 `SUCCESS_NO_INFO`，可在同一事务中按业务键复核最终状态，或像[角色授权](../../../admin/rights/sys-role-auth.md#分配与撤回)一样逐条写入和校验。布尔结果无法代替逐行检查。

## 空集合与版本

布尔批量方法的单参重载默认每批 `1000` 条，传入 `null` 或空集合时返回 `false`。指定 `batchSize` 的三个重载直接继承 MyBatis-Plus 的 `CrudRepository` 实现。通过 Spring 管理的服务调用时，批量方法按事务执行，抛出 `Exception` 时回滚。版本冲突导致部分记录更新零行时，方法仍可能返回 `true`。需要整批命中时，按上例检查明细并抛出异常。

明细方法均委托 MyBatis-Plus 的批量 Mapper，保留原生分组结果。参数为 `null` 或空集合时返回空列表。两类批量方法的 `batchSize` 须大于 `0`。要使用乐观锁，更新实体需携带各自的读取时的版本号。新增和更新按实体映射规则触发审计填充。

批量实体更新采用[完整更新策略](./write.md#完整更新)。只提交部分业务列时请先确定需保留的值，避免清空未填字段。

## 方法速查

| 方法 | 返回值与行为 |
| --- | --- |
| `saveBatch(Collection<T> entities)`、`saveBatch(Collection<T> entities, int batchSize)` | 批量新增，返回原生 `boolean` 结果。 |
| `saveBatchResults(Collection<T> entities)` | 批量新增并返回 `List<BatchResult>`，默认批次大小为 `1000`。 |
| `saveBatchResults(Collection<T> entities, int batchSize)` | 按指定批次大小新增并返回明细。 |
| `saveOrUpdateBatch(Collection<T> entities)`、`saveOrUpdateBatch(Collection<T> entities, int batchSize)` | 按主键逐条新增或更新，返回原生 `boolean` 结果。 |
| `saveOrUpdateBatchResults(Collection<T> entities)` | 按主键逐条判断新增或更新，返回 `List<BatchResult>`，默认批次大小为 `1000`。 |
| `saveOrUpdateBatchResults(Collection<T> entities, int batchSize)` | 按指定批次大小执行保存或更新并返回明细。 |
| `updateBatchById(Collection<T> entities)`、`updateBatchById(Collection<T> entities, int batchSize)` | 按主键批量覆盖完整实体的可更新字段，返回原生 `boolean` 结果。 |
| `updateBatchResultsById(Collection<T> entities)` | 批量覆盖完整实体并返回 `List<BatchResult>`，默认批次大小为 `1000`。 |
| `updateBatchResultsById(Collection<T> entities, int batchSize)` | 按指定批次大小覆盖完整实体并返回明细。 |
