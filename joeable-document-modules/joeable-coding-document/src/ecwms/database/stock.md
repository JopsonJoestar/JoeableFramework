---
pageClass: ecwms-dictionary
---

# 库存管理字段字典

[收货登记](./inbound.md#w-locin-job-act-item)和[盘盈](./internal.md#w-locner-count-item)决定实物从哪里来。库存来源保留货权、产地、包装和监管快照，余额描述当前位置，占用区分移仓计划和出库任务锁定的数量。变动头是同一业务动作的原子边界，变动行记录每个受影响余额。库存和占用都按主单位计量。

`stock_qty ≥ used_qty + frozen_qty`。只有 `STORED` 且 `NORMAL`、所在库位允许拣货的余额可以分配。每个余额的占用量等于相关占用行当前量之和，冻结量等于未释放冻结量之和。已拣货的预占随库存转到复核区，装车减少预占和在库量各一次。

| 动作 | [变动类型](./enums.md#stock-change) | 在库和占用变化 |
| --- | --- | --- |
| 确认收货 | `RECEIVE` | 待上架余额增加，在库增加 |
| 上架 | `PUTAWAY` | 同组两行，待上架余额减少，目标位等量增加 |
| 分配、释放 | `RESERVE`、`RELEASE` | 只增减指定任务对来源余额的占用 |
| 拣货 | `PICK`、`STAGE` | 来源减在库和占用，复核区等量增加 |
| 撤销拣货 | `ROLLBACK` | 已撤销下游复核且未装车时，成对转回实物和占用。取消分配再单独释放占用 |
| 复核、装车草稿 | 无 | 不过账 |
| 装车确认 | `LOAD` | 按实装量同时减少复核区在库和占用 |
| 计划移仓 | `LOCK`、`UNLOCK` | 审核锁定及取消释放。只改占用，实际移仓按本行剩余占用核销 |
| 移仓 | `REMOVE`、`PLACE` | 计划核销本单占用，即时移仓使用未占用且未冻结的份额，两端合计为零 |
| 冻结、解冻 | `FREEZE`、`UNFREEZE` | 只改变冻结量，逐笔关联冻结明细 |
| 盘盈、盘亏 | `GAIN`、`LOSS` | 盘盈按新来源增加在库，盘亏扣减原余额 |

同组转移使用相同的 `stock_event_id` 和 `pair_no`，转出行记负数，转入行记正数。件数、主数量、体积和重量都要守恒。无实物进出的占用与冻结操作只写相应增减量，实物增减量填零。变动明细保留每次的实测增减量，按事件顺序累计可还原各时点的实物量。

按 [过账约束](./conventions.md#posting) 校验操作键和配对。追查一笔装车时，从装车明细的占用主键、库存主键找到任务和来源，再用来源主键回查收货登记或盘盈。

[表结构约定](./conventions.md) · [查看关系图](./relationship.md#stock) · [全部业务表](./index.md)

库存占用按移仓明细或出库任务明细分别追踪。[出库计划](../development/outbound.md)确认时建立来源占用，拣货时转入复核区，装车确认时同步消耗余额和占用。撤销时追加反向事件并填写 `reversed_event_id`，原始来源与流水保留。

## 库存来源表 · `w_stock_origin` {#w-stock-origin}

每条确认收货或独立盘盈一条来源，业务批号相同也不合并。

收货登记与盘盈明细必须且只能选一个来源。创建后不改写。转移和拆托复制来源主键，库龄从首次入库时间计算。质检以当前余额为准。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `stock_origin_id` | `CHAR(32)` | 无 | 库存来源主键 |
| `locin_job_act_item_id` | `CHAR(32)` | `NULL` | 入库作业登记明细主键 → [`w_locin_job_act_item`](./inbound.md#w-locin-job-act-item) |
| `locner_count_item_id` | `CHAR(32)` | `NULL` | 库存盘点明细主键 → [`w_locner_count_item`](./internal.md#w-locner-count-item) |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `shipper_id` | `CHAR(32)` | `NULL` | 货主主键 → [`b_customer`](./basedata.md#b-customer) |
| `supplier_id` | `CHAR(32)` | `NULL` | 供应商主键 → [`b_customer`](./basedata.md#b-customer) |
| `sku_id` | `CHAR(32)` | `NULL` | 商品主键 → [`b_sku`](./basedata.md#b-sku) |
| `sku_code` | `VARCHAR(100)` | `NULL` | 商品代码快照 |
| `customer_sku_code` | `VARCHAR(100)` | `NULL` | 客户商品代码快照 |
| `sku_name` | `VARCHAR(255)` | `NULL` | 商品名称快照 |
| `sku_spec` | `VARCHAR(255)` | `NULL` | 商品规格快照 |
| `sku_model` | `VARCHAR(255)` | `NULL` | 商品型号快照 |
| `barcode` | `VARCHAR(100)` | `NULL` | 商品条码快照 |
| `hs_code` | `VARCHAR(20)` | `NULL` | HS编码快照 |
| `customs_record_no` | `VARCHAR(100)` | `NULL` | 商品备案号快照 |
| `batch_no` | `VARCHAR(50)` | `NULL` | 批次号 |
| `production_date` | `DATE` | `NULL` | 生产日期 |
| `expiry_date` | `DATE` | `NULL` | 到期日期 |
| `country_code` | `CHAR(3)` | `NULL` | 实际原产国代码 → [`b_country`](./basedata.md#b-country).`country_code` |
| `bonded` | `BIT(1)` | `NULL` | 是否保税 |
| `record_code` | `VARCHAR(50)` | `NULL` | 仓库备案代码快照 |
| `customs_ems_no` | `VARCHAR(100)` | `NULL` | 海关账册号快照 |
| `pack_id` | `CHAR(32)` | `NULL` | 包装主键 → [`b_pack`](./basedata.md#b-pack) |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `pack_snapshot` | `JSON` | `NULL` | 包装层级及单位换算快照 |
| `price` | `DECIMAL(18,6)` | `NULL` | 单价 |
| `currency_code` | `CHAR(3)` | `NULL` | 币别代码 → [`b_currency`](./basedata.md#b-currency).`currency_code` |
| `receive_time` | `DATETIME(3)` | `NULL` | 首次入库时间，盘盈取确认时间 |
| `sku_cost_type` | `VARCHAR(30)` | `NULL` | 入库时商品计费分类 |
| `sku_ext_json` | `JSON` | `NULL` | 商品扩展快照 |
| `item_ext_json` | `JSON` | `NULL` | 收货属性快照 |
| `expiry_type` | `VARCHAR(30)` | `NULL` | 收货时有效期计算依据 · [ExpiryTypeEnum](./enums.md#expiry-type) |
| `expiry_days` | `INT` | `NULL` | 有效期天数快照 |
| `converted_area` | `DECIMAL(18,6)` | `NULL` | 单位商品换算面积快照 |
| `converted_volume` | `DECIMAL(18,6)` | `NULL` | 单位商品换算体积快照 |
| `converted_gross_weight` | `DECIMAL(18,6)` | `NULL` | 单位商品换算毛重快照 |
| `converted_net_weight` | `DECIMAL(18,6)` | `NULL` | 单位商品换算净重快照 |
| `area_unit` | `CHAR(3)` | `NULL` | 面积单位代码 |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 永久唯一 | `uk_origin_receipt` | `locin_job_act_item_id` |
| 永久唯一 | `uk_origin_count` | `locner_count_item_id` |
| 普通 | `idx_w_stock_origin_trace` | `warehouse_id, entruster_id, shipper_id, sku_id, batch_no` |
| 普通 | `idx_w_stock_origin_age` | `warehouse_id, receive_time` |
| 普通 | `idx_w_stock_origin_expiry` | `warehouse_id, expiry_date` |
| 普通 | `idx_w_stock_origin_org` | `sys_org_code, create_time` |

- `chk_stock_origin_source` 要求 `(locin_job_act_item_id IS NULL) <> (locner_count_item_id IS NULL)`。

## 库存明细表 · `w_stock_item` {#w-stock-item}

一份库存来源在一个库位、托盘、质量结论和存放阶段下的当前余额。相同属性的独立分拆行可以并存。

只随库存事件更新。收货或盘盈建行，转移时更新两端，属性变更通过新行承接。余额归零后保留以供追溯。委托人、货主和商品取自来源，分配时校验一致。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `stock_item_id` | `CHAR(32)` | 无 | 库存明细主键 |
| `stock_origin_id` | `CHAR(32)` | `NULL` | 库存来源主键 → [`w_stock_origin`](#w-stock-origin) |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `ware_zone_id` | `CHAR(32)` | `NULL` | 库区主键 → [`b_ware_zone`](./basedata.md#b-ware-zone) |
| `ware_bin_id` | `CHAR(32)` | `NULL` | 库位主键 → [`b_ware_bin`](./basedata.md#b-ware-bin) |
| `pallet_no` | `VARCHAR(50)` | `NULL` | 托盘号 |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `shipper_id` | `CHAR(32)` | `NULL` | 货主主键 → [`b_customer`](./basedata.md#b-customer) |
| `sku_id` | `CHAR(32)` | `NULL` | 商品主键 → [`b_sku`](./basedata.md#b-sku) |
| `stock_stage` | `VARCHAR(16)` | `NULL` | 库存存放状态 · [StockStageEnum](./enums.md#stock-stage) |
| `qc_status` | `VARCHAR(30)` | `NULL` | 质检状态代码 · [QcStatusEnum](./enums.md#qc-status) |
| `stock_piece` | `DECIMAL(18,6)` | `NULL` | 在库件数 |
| `stock_qty` | `DECIMAL(18,6)` | `NULL` | 在库数量 |
| `stock_volume` | `DECIMAL(18,6)` | `NULL` | 在库体积 |
| `stock_net_weight` | `DECIMAL(18,6)` | `NULL` | 在库净重 |
| `stock_gross_weight` | `DECIMAL(18,6)` | `NULL` | 在库毛重 |
| `used_qty` | `DECIMAL(18,6)` | `NULL` | 当前占用数量 |
| `frozen_qty` | `DECIMAL(18,6)` | `NULL` | 冻结数量 |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `put_time` | `DATETIME(3)` | `NULL` | 最近一次实际上架时间 |
| `stock_area` | `DECIMAL(18,6)` | `NULL` | 在库占用面积 |
| `area_unit` | `CHAR(3)` | `NULL` | 面积单位代码 |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 普通 | `idx_w_stock_item_allocation` | `warehouse_id, entruster_id, shipper_id, sku_id, stock_stage, qc_status, deleted` |
| 普通 | `idx_w_stock_item_origin` | `stock_origin_id, deleted` |
| 普通 | `idx_w_stock_item_position` | `ware_bin_id, deleted, stock_stage` |
| 普通 | `idx_w_stock_item_pallet` | `warehouse_id, pallet_no, deleted` |
| 普通 | `idx_w_stock_item_org` | `sys_org_code, deleted, create_time` |

- `chk_stock_item_qty` 要求 `stock_qty >= 0 AND used_qty >= 0 AND frozen_qty >= 0 AND used_qty + frozen_qty <= stock_qty`。

## 库存占用表 · `w_stock_used` {#w-stock-used}

占用必须指向移仓明细或出库任务中的一项。每个来源业务行与实际库存之间只保留一条占用记录。拣选位和复核区分别记账。

移仓审核执行 `LOCK`，取消执行 `UNLOCK`，实际移出时扣减该行剩余占用和实际库存。出库分配增加占用，取消释放。拣货从来源行转到复核区目标行，装车扣减对应余额。当前占用量等于累计增加的占用量减去转出量、释放量和实装量，归零行继续保留。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `stock_used_id` | `CHAR(32)` | 无 | 库存占用主键 |
| `locner_move_item_id` | `CHAR(32)` | `NULL` | 移仓明细主键 → [`w_locner_move_item`](./internal.md#w-locner-move-item) |
| `locout_job_task_item_id` | `CHAR(32)` | `NULL` | 出库作业任务明细主键 → [`w_locout_job_task_item`](./outbound.md#w-locout-job-task-item) |
| `stock_item_id` | `CHAR(32)` | `NULL` | 库存明细主键 → [`w_stock_item`](#w-stock-item) |
| `used_qty` | `DECIMAL(18,6)` | `NULL` | 当前占用数量 |
| `in_qty` | `DECIMAL(18,6)` | `NULL` | 累计增加的占用量，含拣货转入 |
| `out_qty` | `DECIMAL(18,6)` | `NULL` | 累计拣货或移仓转出量 |
| `release_qty` | `DECIMAL(18,6)` | `NULL` | 累计取消释放量 |
| `load_qty` | `DECIMAL(18,6)` | `NULL` | 累计实际装车量 |
| `used_time` | `DATETIME(3)` | `NULL` | 最近增加占用的时间 |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 永久唯一 | `uk_stock_used_move_stock` | `locner_move_item_id, stock_item_id` |
| 永久唯一 | `uk_stock_used_task_stock` | `locout_job_task_item_id, stock_item_id` |
| 普通 | `idx_w_stock_used_stock` | `stock_item_id, deleted, used_qty` |
| 普通 | `idx_w_stock_used_org` | `sys_org_code, deleted, create_time` |

- `chk_stock_used_balance` 要求 `used_qty >= 0 AND used_qty = in_qty - out_qty - release_qty - load_qty`。
- `chk_stock_used_total` 要求 `in_qty >= 0 AND out_qty >= 0 AND release_qty >= 0 AND load_qty >= 0`。

## 库存变动记录表 · `w_stock_event` {#w-stock-event}

一笔不可拆分的过账动作，可包含多条库存变动明细。

同一次操作重试必须复用业务执行键。库存、占用、来源单据与流水在同一事务内提交。完全冲销写新事件且唯一引用原事件，不修改旧记录。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `stock_event_id` | `CHAR(32)` | 无 | 库存变动记录主键 |
| `event_key` | `VARCHAR(160)` | `NULL` | 业务执行键，同一操作重试不变 |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `biz_table` | `VARCHAR(64)` | `NULL` | 来源业务主表名 · [来源对照](./conventions.md#source) |
| `biz_id` | `CHAR(32)` | `NULL` | 来源主表主键 · [来源对照](./conventions.md#source) |
| `biz_no` | `VARCHAR(80)` | `NULL` | 来源业务单号快照 |
| `event_time` | `DATETIME(3)` | `NULL` | 业务发生时间 |
| `operator_id` | `CHAR(32)` | `NULL` | 操作人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `reversed_event_id` | `CHAR(32)` | `NULL` | 被完整冲销的原事件主键 → [`w_stock_event`](#w-stock-event) |
| `request_hash` | `CHAR(64)` | `NULL` | 原始请求内容的 SHA-256 摘要，同一执行键重试时比对 |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 永久唯一 | `uk_stock_event_key` | `event_key` |
| 永久唯一 | `uk_stock_event_reversal` | `reversed_event_id` |
| 普通 | `idx_w_stock_event_source` | `biz_table, biz_id` |
| 普通 | `idx_w_stock_event_time` | `warehouse_id, event_time, create_time, stock_event_id` |
| 普通 | `idx_w_stock_event_org` | `sys_org_code, create_time` |

## 库存变动明细表 · `w_stock_event_item` {#w-stock-event-item}

一次过账中一条库存余额的有符号变化。转移的两端共用事件和组号。

按行号记录变动前后数量和差额。占用操作关联具体占用行，冻结关联来源冻结明细。业务时间取事件头，历史核算按事件整体处理。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `stock_event_item_id` | `CHAR(32)` | 无 | 库存变动明细主键 |
| `stock_event_id` | `CHAR(32)` | `NULL` | 库存变动记录主键 → [`w_stock_event`](#w-stock-event) |
| `line_no` | `INT` | `NULL` | 行号 |
| `pair_no` | `INT` | `NULL` | 同一转移的配对组号 |
| `change_type` | `VARCHAR(32)` | `NULL` | 库存变动类型 · [StockChangeEnum](./enums.md#stock-change) |
| `biz_item_id` | `CHAR(32)` | `NULL` | 来源业务明细主键 · [来源对照](./conventions.md#source) |
| `stock_origin_id` | `CHAR(32)` | `NULL` | 库存来源主键 → [`w_stock_origin`](#w-stock-origin) |
| `stock_item_id` | `CHAR(32)` | `NULL` | 库存明细主键 → [`w_stock_item`](#w-stock-item) |
| `stock_used_id` | `CHAR(32)` | `NULL` | 库存占用主键 → [`w_stock_used`](#w-stock-used) |
| `ware_bin_id` | `CHAR(32)` | `NULL` | 库位主键 → [`b_ware_bin`](./basedata.md#b-ware-bin) |
| `pallet_no` | `VARCHAR(50)` | `NULL` | 托盘号 |
| `stock_stage` | `VARCHAR(16)` | `NULL` | 库存存放状态 · [StockStageEnum](./enums.md#stock-stage) |
| `qc_status` | `VARCHAR(30)` | `NULL` | 质检状态代码 · [QcStatusEnum](./enums.md#qc-status) |
| `before_qty` | `DECIMAL(18,6)` | `NULL` | 变动前在库数量 |
| `delta_piece` | `DECIMAL(18,6)` | `NULL` | 变动件数 |
| `delta_qty` | `DECIMAL(18,6)` | `NULL` | 变动数量 |
| `delta_volume` | `DECIMAL(18,6)` | `NULL` | 变动体积 |
| `delta_net_weight` | `DECIMAL(18,6)` | `NULL` | 变动净重 |
| `delta_gross_weight` | `DECIMAL(18,6)` | `NULL` | 变动毛重 |
| `after_qty` | `DECIMAL(18,6)` | `NULL` | 变动后在库数量 |
| `before_used_qty` | `DECIMAL(18,6)` | `NULL` | 变动前占用量 |
| `delta_used_qty` | `DECIMAL(18,6)` | `NULL` | 占用增减量 |
| `after_used_qty` | `DECIMAL(18,6)` | `NULL` | 变动后占用量 |
| `before_frozen_qty` | `DECIMAL(18,6)` | `NULL` | 变动前冻结量 |
| `delta_frozen_qty` | `DECIMAL(18,6)` | `NULL` | 冻结增减量 |
| `after_frozen_qty` | `DECIMAL(18,6)` | `NULL` | 变动后冻结量 |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `delta_area` | `DECIMAL(18,6)` | `NULL` | 变动面积 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 永久唯一 | `uk_stock_event_line` | `stock_event_id, line_no` |
| 普通 | `idx_w_stock_event_item_balance` | `stock_item_id, create_time` |
| 普通 | `idx_w_stock_event_item_origin` | `stock_origin_id, stock_event_id` |
| 普通 | `idx_w_stock_event_item_used` | `stock_used_id, stock_event_id` |
| 普通 | `idx_w_stock_event_item_source` | `biz_item_id, change_type` |
| 普通 | `idx_w_stock_event_item_org` | `sys_org_code, create_time` |

- `chk_stock_event_qty` 要求 `before_qty + delta_qty = after_qty`。
- `chk_stock_event_used` 要求 `before_used_qty + delta_used_qty = after_used_qty`。
- `chk_stock_event_frozen` 要求 `before_frozen_qty + delta_frozen_qty = after_frozen_qty`。
