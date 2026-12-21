---
pageClass: ecwms-dictionary
---

# 作业规则字段字典

[规则维护和试算](../development/index.md#operation-rules)使用以下六张表。应用创建主规则时明确写入停用，`enabled` 的表级默认值仅描述 DDL。`rulePriority` 是非负整数，`ruleOrder` 是正整数。主规则的 `version` 控制整套配置的并发修改。

规则头决定适用范围，明细决定执行顺序。先限制仓库、启用状态及有效记录，再匹配委托人、商品或承运商。同优先级存在重叠且不能唯一选择时拒绝启用。执行时只取一套规则，按 `rule_order` 升序处理。禁用不改写既有计划、分配或波次。

`rule_code` 标识具体业务处理步骤，`rule_params` 只保存该步骤允许的参数。拣货的计量维度和缺失效期策略使用独立列，避免与 JSON 重复定义。未知步骤或非法参数阻止执行，不把 JSON 当作 SQL 或脚本。

[表结构约定](./conventions.md) · [查看关系图](./relationship.md#rule) · [全部业务表](./index.md)

## 上架规则表 · `b_put_rule` {#b-put-rule}

一个仓库下的一套上架条件。委托人和商品留空表示不限。

收货审核后选定规则，生成的计划保留规则主键及命中条件。编辑时校验适用范围和优先级，启用后按优先级从小到大匹配。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `put_rule_id` | `CHAR(32)` | 无 | 上架规则主键 |
| `put_rule_name` | `VARCHAR(100)` | `NULL` | 上架规则名称 |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `sku_id` | `CHAR(32)` | `NULL` | 商品主键 → [`b_sku`](./basedata.md#b-sku) |
| `rule_priority` | `INT` | `NULL` | 优先级，较小者优先 |
| `enabled` | `BIT(1)` | `b'1'` | 是否启用 |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 普通 | `idx_b_put_rule_match` | `warehouse_id, deleted, enabled, rule_priority` |
| 普通 | `idx_b_put_rule_entruster` | `entruster_id, deleted, sku_id` |

## 上架规则明细表 · `b_put_rule_item` {#b-put-rule-item}

一个上架规则中的一个执行步骤。

保存时按规则代码检查参数与计量维度。同一规则中有效步骤顺序唯一，停用的步骤仍保留顺序。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `put_rule_item_id` | `CHAR(32)` | 无 | 上架规则明细主键 |
| `put_rule_id` | `CHAR(32)` | `NULL` | 上架规则主键 → [`b_put_rule`](#b-put-rule) |
| `rule_code` | `VARCHAR(50)` | `NULL` | [作业规则项目](./enums.md#rule-code) |
| `rule_params` | `JSON` | `NULL` | 条件和值，按步骤代码解释 |
| `rule_order` | `INT` | `NULL` | 规则执行顺序 |
| `enabled` | `BIT(1)` | `b'1'` | 是否启用 |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 有效记录唯一 | `uk_put_rule_order_deleted` | `put_rule_id, rule_order, deleted` |

## 拣货规则表 · `b_pick_rule` {#b-pick-rule}

一个仓库下的一套拣货条件。委托人和商品留空表示不限。

分配时对候选库存排序，选择结果保存在拣货明细。编辑时校验适用范围和优先级，启用后按优先级从小到大匹配。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `pick_rule_id` | `CHAR(32)` | 无 | 拣货规则主键 |
| `pick_rule_name` | `VARCHAR(100)` | `NULL` | 拣货规则名称 |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `sku_id` | `CHAR(32)` | `NULL` | 商品主键 → [`b_sku`](./basedata.md#b-sku) |
| `rule_priority` | `INT` | `NULL` | 优先级，较小者优先 |
| `enabled` | `BIT(1)` | `b'1'` | 是否启用 |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 普通 | `idx_b_pick_rule_match` | `warehouse_id, deleted, enabled, rule_priority` |
| 普通 | `idx_b_pick_rule_entruster` | `entruster_id, deleted, sku_id` |

## 拣货规则明细表 · `b_pick_rule_item` {#b-pick-rule-item}

一个拣货规则中的一个执行步骤。

保存时按规则代码检查参数与计量维度。同一规则中有效步骤顺序唯一，停用的步骤仍保留顺序。有效期排序步骤需明确缺失有效期处理方式。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `pick_rule_item_id` | `CHAR(32)` | 无 | 拣货规则明细主键 |
| `pick_rule_id` | `CHAR(32)` | `NULL` | 拣货规则主键 → [`b_pick_rule`](#b-pick-rule) |
| `rule_code` | `VARCHAR(50)` | `NULL` | [作业规则项目](./enums.md#rule-code) |
| `rule_params` | `JSON` | `NULL` | 条件和值，按步骤代码解释 |
| `measure_dimension` | `VARCHAR(20)` | `NULL` | 作业计量维度 · [MeasureDimensionEnum](./enums.md#measure-dimension) |
| `missing_expiry_policy` | `VARCHAR(12)` | `NULL` | 缺失有效期处理方式 · [MissingExpiryPolicyEnum](./enums.md#missing-expiry-policy) |
| `rule_order` | `INT` | `NULL` | 规则执行顺序 |
| `enabled` | `BIT(1)` | `b'1'` | 是否启用 |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 有效记录唯一 | `uk_pick_rule_order_deleted` | `pick_rule_id, rule_order, deleted` |

## 波次规则表 · `b_wave_rule` {#b-wave-rule}

一个仓库下的一套波次条件。委托人和承运商留空表示不限。

按时间范围筛选出库单并组波，已经生成的波次不随规则修改。编辑时校验适用范围和优先级，启用后按优先级从小到大匹配。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `wave_rule_id` | `CHAR(32)` | 无 | 波次规则主键 |
| `wave_rule_name` | `VARCHAR(100)` | `NULL` | 波次规则名称 |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `carrier_id` | `CHAR(32)` | `NULL` | 承运商主键 → [`b_customer`](./basedata.md#b-customer) |
| `cron_expression` | `VARCHAR(100)` | `NULL` | Cron表达式 |
| `max_order_count` | `INT` | `NULL` | 最大订单数量 |
| `rule_priority` | `INT` | `NULL` | 优先级，较小者优先 |
| `enabled` | `BIT(1)` | `b'1'` | 是否启用 |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 普通 | `idx_b_wave_rule_match` | `warehouse_id, deleted, enabled, rule_priority` |
| 普通 | `idx_b_wave_rule_entruster` | `entruster_id, deleted, carrier_id` |

## 波次规则明细表 · `b_wave_rule_item` {#b-wave-rule-item}

一个波次规则中的一个执行步骤。

保存时按规则代码检查参数与计量维度。同一规则中有效步骤顺序唯一，停用的步骤仍保留顺序。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `wave_rule_item_id` | `CHAR(32)` | 无 | 波次规则明细主键 |
| `wave_rule_id` | `CHAR(32)` | `NULL` | 波次规则主键 → [`b_wave_rule`](#b-wave-rule) |
| `rule_code` | `VARCHAR(50)` | `NULL` | [作业规则项目](./enums.md#rule-code) |
| `rule_params` | `JSON` | `NULL` | 条件和值，按步骤代码解释 |
| `rule_order` | `INT` | `NULL` | 规则执行顺序 |
| `enabled` | `BIT(1)` | `b'1'` | 是否启用 |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 有效记录唯一 | `uk_wave_rule_order_deleted` | `wave_rule_id, rule_order, deleted` |
