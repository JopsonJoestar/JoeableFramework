---
pageClass: ecwms-dictionary
---

# 费用管理字段字典

同一合同只能使用一个币别，费率币别必须与合同相同。合同、费率均须审核、启用并覆盖业务时间，生效区间左闭右开。实装按装车明细取量，同次执行的多笔库存来源统一计价。按作业一次收费时，等整项作业完成后以作业主键去重。

确认装车时，[库存变动](./stock.md#w-stock-event-item)记 `LOAD`，装车作业费使用[计费节点](./enums.md#cost-node) `LOADING`。仓租使用 `STORAGE` 节点和 `RENT` 费率代码，按仓库本地日期归集当日实际流出。分两车跨日装完时，两次库存流出各归实装当天。

`billing_key` 按合同收费项目、结算方、收支方向、计费节点、业务对象和所属期间确定。同一事实重试保持键和版本不变。重算锁定当前版本，取消未审核的旧项并建立后继版本，已审核单用单独冲销或补差，不覆盖原值。手工项使用独立录入标识。

[仓租方式](./enums.md#rent-method) 决定计费取值。日界按仓库时区，取当地零点至次日零点。先统一计费单位，再按业务时间、记账时间、事件主键顺序逐个事件核算。内部转移合并两端后计算峰值。不得把不同来源各自的峰值相加。按合同费率锁定核算范围和日期，只有最新有效版本参与新账单。

[计价与结算](../development/cost.md) · [表结构约定](./conventions.md) · [查看关系图](./relationship.md#cost) · [全部业务表](./index.md)

## 计费合同表 · `f_cost_contract` {#f-cost-contract}

一份与结算客户约定仓库、委托人、币别及服务期限的合同。

审核后按有效区间匹配。指定货主时只计该货主，未指定则覆盖该委托人。合同条款变化以新合同版本号建档并衔接生效区间，已结费用保留原依据。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `cost_contract_id` | `CHAR(32)` | 无 | 计费合同主键 |
| `contract_no` | `VARCHAR(60)` | `NULL` | 合同编号 |
| `revision_no` | `INT` | `NULL` | 合同版本号 |
| `contract_name` | `VARCHAR(150)` | `NULL` | 合同名称 |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `shipper_id` | `CHAR(32)` | `NULL` | 货主主键 → [`b_customer`](./basedata.md#b-customer) |
| `cost_customer_id` | `CHAR(32)` | `NULL` | 结算客户主键 → [`b_customer`](./basedata.md#b-customer) |
| `ie_tag` | `TINYINT` | `NULL` | 收支方向 |
| `settlement_day` | `TINYINT` | `1` | 每月账期起始日，超出月末时取月末 |
| `free_days` | `INT` | `0` | 免租天数 |
| `rent_start` | `VARCHAR(16)` | `'RECEIPT'` | 免租起算方式 · [业务字典](./enums.md#rent-start) |
| `service_role` | `VARCHAR(30)` | `NULL` | 支出结算的实际服务角色 |
| `currency_code` | `CHAR(3)` | `NULL` | 币别代码 → [`b_currency`](./basedata.md#b-currency).`currency_code` |
| `rent_method` | `VARCHAR(16)` | `NULL` | 仓租日计量方式 · [RentMethodEnum](./enums.md#rent-method) |
| `effective_start_time` | `DATETIME(3)` | `NULL` | 生效开始时间 |
| `effective_end_time` | `DATETIME(3)` | `NULL` | 生效结束时间 |
| `audit_id` | `CHAR(32)` | `NULL` | 审核人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `audit_time` | `DATETIME(3)` | `NULL` | 审核时间 |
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
| 永久唯一 | `uk_cost_contract_revision` | `contract_no, revision_no` |
| 普通 | `idx_f_cost_contract_scope` | `warehouse_id, entruster_id, deleted, enabled, effective_start_time` |
| 普通 | `idx_f_cost_contract_settle` | `cost_customer_id, currency_code, deleted` |
| 普通 | `idx_f_cost_contract_org` | `sys_org_code, deleted, create_time` |



## 合同费率关系表 · `f_cost_contract_rate` {#f-cost-contract-rate}

一份合同适用的一条费率。

绑定时校验仓库、币别和有效期交集。相同计费项目和收支方向按优先级选择唯一费率，区间相交且同优先级的冲突配置不允许审核。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `cost_contract_rate_id` | `CHAR(32)` | 无 | 合同费率关系主键 |
| `cost_contract_id` | `CHAR(32)` | `NULL` | 计费合同主键 → [`f_cost_contract`](#f-cost-contract) |
| `cost_rate_id` | `CHAR(32)` | `NULL` | 费率主键 → [`f_cost_rate`](#f-cost-rate) |
| `sku_cost_type` | `VARCHAR(30)` | `NULL` | 适用商品计费分类 |
| `bonded` | `BIT(1)` | `NULL` | 适用保税属性 |
| `job_mode` | `VARCHAR(30)` | `NULL` | 适用作业方式 |
| `rate_priority` | `INT` | `NULL` | 匹配优先级，较小者优先 |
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
| 有效记录唯一 | `uk_contract_rate_deleted` | `cost_contract_id, cost_rate_id, (IF(deleted = 0, 0, NULL))` |
| 普通 | `idx_f_cost_contract_rate_lookup` | `cost_contract_id, deleted, enabled, rate_priority` |
| 普通 | `idx_f_cost_contract_rate_rate` | `cost_rate_id, deleted` |



## 费率表 · `f_cost_rate` {#f-cost-rate}

一个仓库的一版计价条件与单价，费率代码表示收费项目。

审核时固定计量依据、阶梯及计价规则。业务节点逐项校验。生效后调整价格应创建新的费率记录，费率编号永久占用。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `cost_rate_id` | `CHAR(32)` | 无 | 费率主键 |
| `rate_name` | `VARCHAR(150)` | `NULL` | 费率名称 |
| `rate_no` | `VARCHAR(60)` | `NULL` | 费率编号 |
| `cost_rate_code` | `VARCHAR(50)` | `NULL` | 费率代码 · [CostRateCodeEnum](./enums.md#cost-rate-code) |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `cost_mode` | `VARCHAR(30)` | `NULL` | 计费模式 · [CostModeEnum](./enums.md#cost-mode) |
| `charge_scope` | `VARCHAR(16)` | `NULL` | 计费范围 · [业务字典](./enums.md#charge-scope) |
| `minimum_amount` | `DECIMAL(20,6)` | `NULL` | 最低收费金额 |
| `minimum_cycle` | `VARCHAR(16)` | `NULL` | 仓租保底周期 · [业务字典](./enums.md#minimum-cycle) |
| `cost_basis` | `VARCHAR(30)` | `NULL` | 计费依据 · [CostBasisEnum](./enums.md#cost-basis) |
| `cost_unit` | `CHAR(3)` | `NULL` | 计费单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `price` | `DECIMAL(18,6)` | `NULL` | 单价 |
| `currency_code` | `CHAR(3)` | `NULL` | 币别代码 → [`b_currency`](./basedata.md#b-currency).`currency_code` |
| `sku_cost_type` | `VARCHAR(30)` | `NULL` | 适用商品计费分类 |
| `ie_tag` | `TINYINT` | `NULL` | 费用收支方向 · [CostDirectionEnum](./enums.md#cost-direction) |
| `bonded` | `BIT(1)` | `NULL` | 是否保税 |
| `job_mode` | `VARCHAR(30)` | `NULL` | 作业方式代码 · [JobModeEnum](./enums.md#job-mode) |
| `business_nodes` | `JSON` | `NULL` | 适用业务节点编码数组 · [CostNodeEnum](./enums.md#cost-node) |
| `formula_code` | `VARCHAR(50)` | `NULL` | 计费公式处理器 · [业务字典](./enums.md#cost-formula) |
| `formula_params` | `JSON` | `NULL` | 计费公式参数 |
| `effective_start_time` | `DATETIME(3)` | `NULL` | 生效开始时间 |
| `effective_end_time` | `DATETIME(3)` | `NULL` | 生效结束时间 |
| `audit_id` | `CHAR(32)` | `NULL` | 审核人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `audit_time` | `DATETIME(3)` | `NULL` | 审核时间 |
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
| 永久唯一 | `uk_cost_rate_no` | `rate_no` |
| 普通 | `idx_f_cost_rate_match` | `warehouse_id, cost_rate_code, deleted, enabled, effective_start_time` |
| 普通 | `idx_f_cost_rate_org` | `sys_org_code, deleted, create_time` |



## 费率区间表 · `f_cost_rate_range` {#f-cost-rate-range}

一条费率的一个左闭右开分段。

保存时按开始值校验顺序及重叠，只有最后一段可不设上界。单价使用所属费率的币别和计费单位。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `cost_rate_range_id` | `CHAR(32)` | 无 | 费率区间主键 |
| `cost_rate_id` | `CHAR(32)` | `NULL` | 费率主键 → [`f_cost_rate`](#f-cost-rate) |
| `range_start` | `DECIMAL(18,6)` | `NULL` | 区间起始值 |
| `range_end` | `DECIMAL(18,6)` | `NULL` | 区间结束值 |
| `price` | `DECIMAL(18,6)` | `NULL` | 单价 |
| `range_order` | `INT` | `NULL` | 区间顺序 |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 有效记录唯一 | `uk_cost_rate_range_order_deleted` | `cost_rate_id, range_order, (IF(deleted = 0, 0, NULL))` |
| 普通 | `idx_f_cost_rate_range_range` | `cost_rate_id, deleted, range_start` |

- `chk_rate_range_bounds` 要求 `range_end > range_start`。

## 每日仓租计费依据表 · `f_cost_rent_day` {#f-cost-rent-day}

一个合同费率在仓库本地自然日的一版核算结果。

以合同的客户和货主范围、费率的计费分类及统一计费单位聚合。按库存事件时间重放，整笔事件后取峰值。补录后创建新版本并重算受影响的后续日期，保留旧依据。

日末结存取 `closing_value`，当日占用取 `opening_value + inbound_value + gain_value`，日内峰值取期初与逐笔事件后结存的最大值。三项都保存，合同选中的一项写入 `cost_value`。例如期初为零，收 100、装走 40、再收 30，三项依次是 90、130 和 100。任务预占量不参与这三项计算。

按本版记账截止时间识别冲销关系。完整冲销的原事件与对应的反向事件在重算中成对排除，保留两笔流水。冲销跨日时，从原业务日重算，避免把纠错产生的正向数量当作一次新收货。保存计算范围、当时采用的换算比例及事件边界，日后以同一口径复核。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `cost_rent_day_id` | `CHAR(32)` | 无 | 每日仓租计费依据主键 |
| `cost_contract_rate_id` | `CHAR(32)` | `NULL` | 合同费率关系主键 → [`f_cost_contract_rate`](#f-cost-contract-rate) |
| `rent_date` | `DATE` | `NULL` | 仓库本地计费日 |
| `revision_no` | `INT` | `NULL` | 重算版本，从1开始 |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `time_zone` | `VARCHAR(64)` | `NULL` | 仓库业务时区 |
| `rent_method` | `VARCHAR(16)` | `NULL` | 仓租日计量方式 · [RentMethodEnum](./enums.md#rent-method) |
| `cost_basis` | `VARCHAR(30)` | `NULL` | 计费依据 · [CostBasisEnum](./enums.md#cost-basis) |
| `cost_unit` | `CHAR(3)` | `NULL` | 计费单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `opening_value` | `DECIMAL(18,6)` | `NULL` | 期初计量值 |
| `inbound_value` | `DECIMAL(18,6)` | `NULL` | 当日外部收货量 |
| `outbound_value` | `DECIMAL(18,6)` | `NULL` | 当日装车流出量 |
| `gain_value` | `DECIMAL(18,6)` | `NULL` | 盘盈增加量 |
| `loss_value` | `DECIMAL(18,6)` | `NULL` | 盘亏减少量 |
| `pallet_delta_value` | `DECIMAL(18,6)` | `0` | 内部换托、合托、拆托净变动 |
| `free_value` | `DECIMAL(18,6)` | `NULL` | 期末免租量 |
| `matured_value` | `DECIMAL(18,6)` | `NULL` | 当日免租到期转入量 |
| `billable_opening` | `DECIMAL(18,6)` | `NULL` | 应计期初 |
| `billable_closing` | `DECIMAL(18,6)` | `NULL` | 应计结存 |
| `billable_peak` | `DECIMAL(18,6)` | `NULL` | 同时点应计峰值 |
| `calculation_hash` | `CHAR(64)` | `NULL` | 核算输入和结果摘要 |
| `closing_value` | `DECIMAL(18,6)` | `NULL` | 日末结存 |
| `occupied_value` | `DECIMAL(18,6)` | `NULL` | 当日占用量 |
| `peak_value` | `DECIMAL(18,6)` | `NULL` | 同一范围日内峰值 |
| `peak_event_id` | `CHAR(32)` | `NULL` | 首次达到峰值的事件，期初最高时留空 → [`w_stock_event`](./stock.md#w-stock-event) |
| `cost_value` | `DECIMAL(18,6)` | `NULL` | 选定口径的计费值 |
| `cutoff_time` | `DATETIME(3)` | `NULL` | 纳入事件的记账截止时间 |
| `basis_snapshot` | `JSON` | `NULL` | 范围、换算、事件边界及计量依据快照 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 永久唯一 | `uk_cost_rent_revision` | `cost_contract_rate_id, rent_date, revision_no` |
| 普通 | `idx_f_cost_rent_day_warehouse` | `warehouse_id, rent_date` |
| 普通 | `idx_f_cost_rent_day_org` | `sys_org_code, rent_date` |

- `chk_rent_closing` 要求 `closing_value = opening_value + inbound_value + gain_value - outbound_value - loss_value + pallet_delta_value`。

## 费用表 · `f_cost` {#f-cost}

一份合同下同一结算客户、同一币别的一张费用单。

按有效明细分别汇总收入和支出，币别不得混用。审核后保留结算主体及币别精度。已结更正另立冲销或补差单。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `cost_id` | `CHAR(32)` | 无 | 费用主键 |
| `cost_type` | `VARCHAR(16)` | `NULL` | 费用单类型 · [业务字典](./enums.md#cost-type) |
| `cost_status` | `TINYINT` | `0` | 费用单状态 · [业务字典](./enums.md#cost-status) |
| `ie_tag` | `TINYINT` | `NULL` | 收支方向 |
| `original_cost_id` | `CHAR(32)` | `NULL` | 原费用单主键 → [原费用单](#f-cost) |
| `event_key` | `VARCHAR(220)` | `NULL` | 生成执行键 |
| `request_hash` | `CHAR(64)` | `NULL` | 生成请求摘要 |
| `calculation_hash` | `CHAR(64)` | `NULL` | 确认核算摘要 |
| `cost_no` | `VARCHAR(80)` | `NULL` | 费用单号 |
| `cost_contract_id` | `CHAR(32)` | `NULL` | 计费合同主键 → [`f_cost_contract`](#f-cost-contract) |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `cost_customer_id` | `CHAR(32)` | `NULL` | 费用关系人主键 → [`b_customer`](./basedata.md#b-customer) |
| `cost_customer_name` | `VARCHAR(255)` | `NULL` | 结算客户名称快照 |
| `currency_code` | `CHAR(3)` | `NULL` | 币别代码 → [`b_currency`](./basedata.md#b-currency).`currency_code` |
| `decimal_places` | `TINYINT` | `NULL` | 结算金额小数位快照 |
| `cost_start_time` | `DATETIME(3)` | `NULL` | 区间计费开始时间 |
| `cost_end_time` | `DATETIME(3)` | `NULL` | 区间计费结束时间 |
| `income_amount` | `DECIMAL(20,6)` | `NULL` | 收入金额 |
| `adjust_reason` | `VARCHAR(500)` | `NULL` | 调整原因 |
| `adjust_amount` | `DECIMAL(20,6)` | `NULL` | 差额调整金额 |
| `reconcile_json` | `JSON` | `NULL` | 对账处理历史 |
| `contact_name` | `VARCHAR(100)` | `NULL` | 客户联系人 |
| `confirm_time` | `DATETIME(3)` | `NULL` | 客户确认时间 |
| `confirm_id` | `CHAR(32)` | `NULL` | 登记确认人主键 |
| `expense_amount` | `DECIMAL(20,6)` | `NULL` | 支出金额 |
| `audit_id` | `CHAR(32)` | `NULL` | 审核人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `audit_time` | `DATETIME(3)` | `NULL` | 审核时间 |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 永久唯一 | `uk_cost_no` | `cost_no` |
| 永久唯一 | `uk_cost_event` | `event_key` |
| 普通 | `idx_f_cost_original` | `original_cost_id, cost_status` |
| 普通 | `idx_f_cost_settle` | `cost_customer_id, currency_code, deleted, cost_start_time` |
| 普通 | `idx_f_cost_contract` | `cost_contract_id, deleted, cost_end_time` |
| 普通 | `idx_f_cost_org` | `sys_org_code, deleted, create_time` |



## 费用明细表 · `f_cost_item` {#f-cost-item}

一笔收费或支出，来源为作业、日租依据或独立手工录入。

自动项按计费对象和合同项目生成稳定计费键，取消与重新计费保留版本链。装车分批时按实装明细追溯。手工项保存录入理由，日租项直接关联日依据。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `cost_item_id` | `CHAR(32)` | 无 | 费用明细主键 |
| `cost_id` | `CHAR(32)` | `NULL` | 费用主键 → [`f_cost`](#f-cost) |
| `cost_contract_rate_id` | `CHAR(32)` | `NULL` | 合同费率关系主键 → [`f_cost_contract_rate`](#f-cost-contract-rate) |
| `billing_key` | `VARCHAR(220)` | `NULL` | 同一收费事实的稳定业务键 |
| `revision_no` | `INT` | `NULL` | 计费版本，从1开始 |
| `original_item_id` | `CHAR(32)` | `NULL` | 被调整的原费用明细主键 → [原费用明细](#f-cost-item) |
| `adjust_reason` | `VARCHAR(500)` | `NULL` | 明细调整原因 |
| `adjust_amount` | `DECIMAL(20,6)` | `NULL` | 明细差额 |
| `charge_scope` | `VARCHAR(16)` | `NULL` | 计费范围 · [业务字典](./enums.md#charge-scope) |
| `billing_object` | `VARCHAR(160)` | `NULL` | 计费对象标识 |
| `source_json` | `JSON` | `NULL` | 业务依据集合与计量快照 |
| `manual_reason` | `VARCHAR(500)` | `NULL` | 手工费用依据 |
| `provider_id` | `CHAR(32)` | `NULL` | 实际服务商主键 |
| `locout_load_no` | `VARCHAR(80)` | `NULL` | 关联装车单号快照 |
| `previous_item_id` | `CHAR(32)` | `NULL` | 上一版费用明细主键 → [`f_cost_item`](#f-cost-item) |
| `loc_job_type` | `VARCHAR(30)` | `NULL` | 作业类型代码 · [CostJobTypeEnum](./enums.md#cost-job-type) |
| `loc_job_id` | `CHAR(32)` | `NULL` | 关联作业主键 · [来源对照](./conventions.md#source) |
| `loc_job_no` | `VARCHAR(80)` | `NULL` | 关联作业单号快照 |
| `loc_job_item_id` | `CHAR(32)` | `NULL` | 来源作业明细主键 · [来源对照](./conventions.md#source) |
| `locout_load_item_id` | `CHAR(32)` | `NULL` | 装车明细主键 → [`w_locout_load_item`](./outbound.md#w-locout-load-item) |
| `cost_rent_day_id` | `CHAR(32)` | `NULL` | 每日仓租依据主键 → [`f_cost_rent_day`](#f-cost-rent-day) |
| `business_node` | `VARCHAR(30)` | `NULL` | 业务节点 · [CostNodeEnum](./enums.md#cost-node) |
| `generation_type` | `VARCHAR(30)` | `NULL` | 费用生成类型代码 · [CostGenerationEnum](./enums.md#cost-generation) |
| `cost_rate_code` | `VARCHAR(50)` | `NULL` | 费率代码 · [CostRateCodeEnum](./enums.md#cost-rate-code) |
| `ie_tag` | `TINYINT` | `NULL` | 费用收支方向 · [CostDirectionEnum](./enums.md#cost-direction) |
| `currency_code` | `CHAR(3)` | `NULL` | 币别代码 → [`b_currency`](./basedata.md#b-currency).`currency_code` |
| `decimal_places` | `TINYINT` | `NULL` | 计费金额小数位快照 |
| `bonded` | `BIT(1)` | `NULL` | 是否保税 |
| `sku_id` | `CHAR(32)` | `NULL` | 商品主键 → [`b_sku`](./basedata.md#b-sku) |
| `sku_code` | `VARCHAR(100)` | `NULL` | 商品代码 |
| `batch_no` | `VARCHAR(50)` | `NULL` | 批次号 |
| `pallet_no` | `VARCHAR(50)` | `NULL` | 托盘号 |
| `pack_id` | `CHAR(32)` | `NULL` | 包装主键 → [`b_pack`](./basedata.md#b-pack) |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `cost_piece` | `DECIMAL(18,6)` | `NULL` | 计费件数 |
| `cost_qty` | `DECIMAL(18,6)` | `NULL` | 计费数量 |
| `cost_volume` | `DECIMAL(18,6)` | `NULL` | 计费体积 |
| `cost_net_weight` | `DECIMAL(18,6)` | `NULL` | 计费净重 |
| `cost_gross_weight` | `DECIMAL(18,6)` | `NULL` | 计费毛重 |
| `cost_basis` | `VARCHAR(30)` | `NULL` | 计费依据 · [CostBasisEnum](./enums.md#cost-basis) |
| `cost_unit` | `CHAR(3)` | `NULL` | 计费单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `cost_value` | `DECIMAL(18,6)` | `NULL` | 计费值 |
| `price` | `DECIMAL(18,6)` | `NULL` | 单价 |
| `amount` | `DECIMAL(20,6)` | `NULL` | 费用金额 |
| `cost_start_time` | `DATETIME(3)` | `NULL` | 区间计费开始时间 |
| `cost_end_time` | `DATETIME(3)` | `NULL` | 区间计费结束时间 |
| `cost_time` | `DATETIME(3)` | `NULL` | 费用时间 |
| `cancel_id` | `CHAR(32)` | `NULL` | 取消人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `cancel_time` | `DATETIME(3)` | `NULL` | 取消时间 |
| `cancel_reason` | `VARCHAR(255)` | `NULL` | 取消原因 |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 永久唯一 | `uk_cost_charge_revision` | `billing_key, revision_no` |
| 永久唯一 | `uk_cost_item_previous` | `previous_item_id` |
| 普通 | `idx_f_cost_item_original` | `original_item_id, deleted` |
| 普通 | `idx_f_cost_item_bill` | `cost_id, deleted, cancel_time` |
| 普通 | `idx_f_cost_item_job` | `loc_job_type, loc_job_id, loc_job_item_id, deleted` |
| 普通 | `idx_f_cost_item_load` | `locout_load_item_id, deleted` |
| 普通 | `idx_f_cost_item_rent` | `cost_rent_day_id, deleted` |
| 普通 | `idx_f_cost_item_org` | `sys_org_code, deleted, create_time` |



## 费用明细费率快照表 · `f_cost_item_rate` {#f-cost-item-rate}

每笔使用费率的费用明细对应一份不可变的取价证据。

生成费用时同事务保存合同适用条件、费率、全部区间、命中区间及计算过程。重算另建明细及快照，历史查询不依赖当前资料。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `cost_item_rate_id` | `CHAR(32)` | 无 | 费用明细费率快照主键 |
| `cost_item_id` | `CHAR(32)` | `NULL` | 费用明细主键 → [`f_cost_item`](#f-cost-item) |
| `cost_rate_id` | `CHAR(32)` | `NULL` | 费率主键 → [`f_cost_rate`](#f-cost-rate) |
| `contract_snapshot` | `JSON` | `NULL` | 合同及适用关系快照 |
| `cost_rate_json` | `JSON` | `NULL` | 费率主表快照 |
| `cost_rate_range_json` | `JSON` | `NULL` | 费率区间快照 |
| `item_rate_range_json` | `JSON` | `NULL` | 费用明细命中区间快照 |
| `calculation_json` | `JSON` | `NULL` | 计费值、单位换算、公式及舍入过程 |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 永久唯一 | `uk_cost_item_snapshot` | `cost_item_id` |
| 普通 | `idx_f_cost_item_rate_rate` | `cost_rate_id` |
| 普通 | `idx_f_cost_item_rate_org` | `sys_org_code, create_time` |
