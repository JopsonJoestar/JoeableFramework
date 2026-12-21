---
pageClass: ecwms-dictionary
---

# 库内管理字段字典

三个流程分别维护单据和明细状态。移仓只改变位置，盘点确认才改变账面量，冻结减少可用量。部分执行的每一次变动均保留独立事件。盘点冻结应在记录基准版本前完成，释放时校验冻结单归属，只释放本次盘点份额。

- [移仓状态](./enums.md#locner-move-status) 按累计执行量在审核、部分和完成之间推进。
- [盘点状态](./enums.md#locner-count-status) 区分完成实盘和完成差异过账。版本漂移时重新核对，不能以旧账面量覆盖现存。
- [冻结状态](./enums.md#locner-frozen-status) 依据冻结余量判断全冻、部分或全部解冻。

[表结构约定](./conventions.md) · [查看关系图](./relationship.md#internal) · [全部业务表](./index.md)

## 库存移仓表 · `w_locner_move` {#w-locner-move}

同一仓库内的一次移位作业。

审核时校验源、目标在同一仓库及可操作范围内。按明细实际移入量累计，部分完成可以继续执行。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locner_move_id` | `CHAR(32)` | 无 | 库存移仓主键 |
| `locner_move_no` | `VARCHAR(80)` | `NULL` | 移仓单号 |
| `locner_move_type` | `VARCHAR(30)` | `NULL` | 库存移仓类型代码 · [LocnerMoveTypeEnum](./enums.md#locner-move-type) |
| `locner_move_status` | `TINYINT` | `NULL` | 库存移仓状态 · [LocnerMoveStatusEnum](./enums.md#locner-move-status) |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `instant` | `BIT(1)` | `b'0'` | 即时移仓 |
| `cancel_reason` | `VARCHAR(500)` | `NULL` | 取消原因 |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `shipper_id` | `CHAR(32)` | `NULL` | 货主主键 → [`b_customer`](./basedata.md#b-customer) |
| `supplier_id` | `CHAR(32)` | `NULL` | 供应商主键 → [`b_customer`](./basedata.md#b-customer) |
| `plan_piece` | `DECIMAL(18,6)` | `NULL` | 计划件数 |
| `plan_qty` | `DECIMAL(18,6)` | `NULL` | 计划数量 |
| `plan_volume` | `DECIMAL(18,6)` | `NULL` | 计划体积 |
| `plan_net_weight` | `DECIMAL(18,6)` | `NULL` | 计划净重 |
| `plan_gross_weight` | `DECIMAL(18,6)` | `NULL` | 计划毛重 |
| `move_piece` | `DECIMAL(18,6)` | `NULL` | 实移件数 |
| `move_qty` | `DECIMAL(18,6)` | `NULL` | 实移数量 |
| `move_volume` | `DECIMAL(18,6)` | `NULL` | 实移体积 |
| `move_net_weight` | `DECIMAL(18,6)` | `NULL` | 实移净重 |
| `move_gross_weight` | `DECIMAL(18,6)` | `NULL` | 实移毛重 |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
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
| 永久唯一 | `uk_locner_move_no` | `locner_move_no` |
| 普通 | `idx_w_locner_move_warehouse` | `warehouse_id, locner_move_status, deleted, create_time` |
| 普通 | `idx_w_locner_move_client` | `entruster_id, shipper_id, deleted, create_time` |
| 普通 | `idx_w_locner_move_org` | `sys_org_code, deleted, create_time` |

## 库存移仓明细表 · `w_locner_move_item` {#w-locner-move-item}

指定来源库存与目标库位、托盘的一项移仓计划。

审核只锁定未冻结且未占用的库存。执行按原单扣减锁定量，取消释放未执行量及其目标容量。分次执行保留累计量及最近执行人，每次转移的目标余额可从配对流水追溯。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locner_move_item_id` | `CHAR(32)` | 无 | 库存移仓明细主键 |
| `locner_move_id` | `CHAR(32)` | `NULL` | 库存移仓主键 → [`w_locner_move`](#w-locner-move) |
| `locner_move_status` | `TINYINT` | `NULL` | 库存移仓状态 · [LocnerMoveStatusEnum](./enums.md#locner-move-status) |
| `stock_item_id` | `CHAR(32)` | `NULL` | 来源库存明细主键 → [`w_stock_item`](./stock.md#w-stock-item) |
| `source_ware_bin_id` | `CHAR(32)` | `NULL` | 来源库位主键 → [`b_ware_bin`](./basedata.md#b-ware-bin) |
| `source_ware_bin_code` | `VARCHAR(50)` | `NULL` | 来源库位代码 |
| `target_ware_bin_id` | `CHAR(32)` | `NULL` | 目标库位主键 → [`b_ware_bin`](./basedata.md#b-ware-bin) |
| `target_ware_bin_code` | `VARCHAR(50)` | `NULL` | 目标库位代码 |
| `source_pallet_no` | `VARCHAR(50)` | `NULL` | 来源托盘号 |
| `target_pallet_no` | `VARCHAR(50)` | `NULL` | 目标托盘号 |
| `plan_piece` | `DECIMAL(18,6)` | `NULL` | 计划件数 |
| `plan_qty` | `DECIMAL(18,6)` | `NULL` | 计划数量 |
| `plan_volume` | `DECIMAL(18,6)` | `NULL` | 计划体积 |
| `plan_net_weight` | `DECIMAL(18,6)` | `NULL` | 计划净重 |
| `plan_gross_weight` | `DECIMAL(18,6)` | `NULL` | 计划毛重 |
| `move_piece` | `DECIMAL(18,6)` | `NULL` | 累计移仓件数 |
| `move_qty` | `DECIMAL(18,6)` | `NULL` | 累计移仓数量 |
| `move_volume` | `DECIMAL(18,6)` | `NULL` | 累计移仓体积 |
| `move_net_weight` | `DECIMAL(18,6)` | `NULL` | 累计移仓净重 |
| `move_gross_weight` | `DECIMAL(18,6)` | `NULL` | 累计移仓毛重 |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `move_id` | `CHAR(32)` | `NULL` | 最近一次移仓执行人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `move_time` | `DATETIME(3)` | `NULL` | 最近一次移仓执行时间 |
| `item_ext_json` | `JSON` | `NULL` | 明细扩展JSON |
| `plan_area` | `DECIMAL(18,6)` | `NULL` | 计划面积 |
| `move_area` | `DECIMAL(18,6)` | `NULL` | 累计移仓面积 |
| `area_unit` | `CHAR(3)` | `NULL` | 面积单位代码 → [`b_unit`](./basedata.md#b-unit) |
| `cancel_qty` | `DECIMAL(18,6)` | `0` | 取消未执行数量 |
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
| 普通 | `idx_w_locner_move_item_head` | `locner_move_id, deleted, locner_move_status` |
| 普通 | `idx_w_locner_move_item_source` | `stock_item_id, deleted` |
| 普通 | `idx_w_locner_move_item_target` | `target_ware_bin_id, deleted` |
| 普通 | `idx_w_locner_move_item_org` | `sys_org_code, deleted, create_time` |

## 库存盘点表 · `w_locner_count` {#w-locner-count}

一个仓库在指定盘点范围内的一次盘点。

计划时固定库存清单、账面值和版本。完成实盘后审核差异，单据到完成状态才能改变账面库存。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locner_count_id` | `CHAR(32)` | 无 | 库存盘点主键 |
| `locner_count_no` | `VARCHAR(80)` | `NULL` | 盘点单号 |
| `locner_count_type` | `VARCHAR(30)` | `NULL` | 库存盘点类型代码 · [LocnerCountTypeEnum](./enums.md#locner-count-type) |
| `locner_count_status` | `TINYINT` | `NULL` | 库存盘点状态 · [LocnerCountStatusEnum](./enums.md#locner-count-status) |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `freeze_scope` | `BIT(1)` | `b'1'` | 冻结盘点范围 |
| `parent_count_id` | `CHAR(32)` | `NULL` | 复盘关联原单 → [`w_locner_count`](./internal.md#w-locner-count) |
| `counter_id` | `CHAR(32)` | `NULL` | 盘点任务领取人 |
| `batch_no` | `VARCHAR(50)` | `NULL` | 盘点批次号 |
| `pallet_no` | `VARCHAR(50)` | `NULL` | 盘点托盘号 |
| `qc_status` | `VARCHAR(30)` | `NULL` | 盘点品质 · [QcStatusEnum](./enums.md#qc-status) |
| `event_start_time` | `DATETIME(3)` | `NULL` | 异动起始时间 |
| `event_end_time` | `DATETIME(3)` | `NULL` | 异动截止时间 |
| `settle_key` | `VARCHAR(160)` | `NULL` | 结算执行键 |
| `settle_hash` | `CHAR(64)` | `NULL` | 结算请求摘要 |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `shipper_id` | `CHAR(32)` | `NULL` | 货主主键 → [`b_customer`](./basedata.md#b-customer) |
| `supplier_id` | `CHAR(32)` | `NULL` | 供应商主键 → [`b_customer`](./basedata.md#b-customer) |
| `locner_count_method` | `VARCHAR(30)` | `NULL` | 盘点方法 · [LocnerCountMethodEnum](./enums.md#locner-count-method) |
| `ware_zone_id` | `CHAR(32)` | `NULL` | 库区主键 → [`b_ware_zone`](./basedata.md#b-ware-zone) |
| `ware_bin_id` | `CHAR(32)` | `NULL` | 库位主键 → [`b_ware_bin`](./basedata.md#b-ware-bin) |
| `sku_id` | `CHAR(32)` | `NULL` | 商品主键 → [`b_sku`](./basedata.md#b-sku) |
| `put_start_time` | `DATETIME(3)` | `NULL` | 上架时间起 |
| `put_end_time` | `DATETIME(3)` | `NULL` | 上架时间止 |
| `planned_time` | `DATETIME(3)` | `NULL` | 盘点基准时间 |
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
| 普通 | `idx_locner_count_operator` | `counter_id, locner_count_status, deleted` |
| 普通 | `idx_locner_count_parent` | `parent_count_id, deleted` |
| 永久唯一 | `uk_locner_count_no` | `locner_count_no` |
| 普通 | `idx_w_locner_count_warehouse` | `warehouse_id, locner_count_status, deleted, create_time` |
| 普通 | `idx_w_locner_count_client` | `entruster_id, shipper_id, deleted, create_time` |
| 普通 | `idx_w_locner_count_org` | `sys_org_code, deleted, create_time` |

## 库存盘点明细表 · `w_locner_count_item` {#w-locner-count-item}

一条账面余额的盘点快照，或一条无账面库存的实物记录。

计划时保存各来源账面量及版本。同一实物组按轮次记录一份实盘总量，禁止按来源行重复合计。复盘保留原轮次，审核的盘亏分摊按来源逐行记账。盘亏不得挤占其他业务预占或冻结，盘盈另建库存来源。无账面行需补齐货主、商品、监管与计量资料。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locner_count_item_id` | `CHAR(32)` | 无 | 库存盘点明细主键 |
| `locner_count_id` | `CHAR(32)` | `NULL` | 库存盘点主键 → [`w_locner_count`](#w-locner-count) |
| `locner_count_status` | `TINYINT` | `NULL` | 库存盘点状态 · [LocnerCountStatusEnum](./enums.md#locner-count-status) |
| `stock_item_id` | `CHAR(32)` | `NULL` | 被盘库存主键，新增盘盈时留空 → [`w_stock_item`](./stock.md#w-stock-item) |
| `stock_version` | `BIGINT` | `NULL` | 盘点基准库存版本 |
| `ware_bin_id` | `CHAR(32)` | `NULL` | 库位主键 → [`b_ware_bin`](./basedata.md#b-ware-bin) |
| `ware_bin_code` | `VARCHAR(50)` | `NULL` | 库位代码 |
| `pallet_no` | `VARCHAR(50)` | `NULL` | 托盘号 |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `shipper_id` | `CHAR(32)` | `NULL` | 货主主键 → [`b_customer`](./basedata.md#b-customer) |
| `supplier_id` | `CHAR(32)` | `NULL` | 供应商主键 → [`b_customer`](./basedata.md#b-customer) |
| `sku_id` | `CHAR(32)` | `NULL` | 商品主键 → [`b_sku`](./basedata.md#b-sku) |
| `pack_id` | `CHAR(32)` | `NULL` | 包装主键 → [`b_pack`](./basedata.md#b-pack) |
| `batch_no` | `VARCHAR(50)` | `NULL` | 批次号 |
| `production_date` | `DATE` | `NULL` | 生产日期 |
| `expiry_date` | `DATE` | `NULL` | 到期日期 |
| `country_code` | `CHAR(3)` | `NULL` | 国别代码 → [`b_country`](./basedata.md#b-country).`country_code` |
| `bonded` | `BIT(1)` | `NULL` | 是否保税 |
| `qc_status` | `VARCHAR(30)` | `NULL` | 质检状态代码 · [QcStatusEnum](./enums.md#qc-status) |
| `stock_piece` | `DECIMAL(18,6)` | `NULL` | 账面件数 |
| `stock_qty` | `DECIMAL(18,6)` | `NULL` | 账面数量 |
| `stock_volume` | `DECIMAL(18,6)` | `NULL` | 账面体积 |
| `stock_net_weight` | `DECIMAL(18,6)` | `NULL` | 账面净重 |
| `stock_gross_weight` | `DECIMAL(18,6)` | `NULL` | 账面毛重 |
| `count_piece` | `DECIMAL(18,6)` | `NULL` | 实盘件数 |
| `count_qty` | `DECIMAL(18,6)` | `NULL` | 实盘数量 |
| `count_volume` | `DECIMAL(18,6)` | `NULL` | 实盘体积 |
| `count_net_weight` | `DECIMAL(18,6)` | `NULL` | 实盘净重 |
| `count_gross_weight` | `DECIMAL(18,6)` | `NULL` | 实盘毛重 |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `frozen` | `BIT(1)` | `NULL` | 是否已按本次盘点冻结 |
| `locner_frozen_item_id` | `CHAR(32)` | `NULL` | 盘点专属冻结明细 → [`w_locner_frozen_item`](#w-locner-frozen-item) |
| `count_id` | `CHAR(32)` | `NULL` | 盘点人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `count_time` | `DATETIME(3)` | `NULL` | 盘点时间 |
| `item_ext_json` | `JSON` | `NULL` | 明细扩展JSON |
| `count_group_id` | `CHAR(32)` | `NULL` | 同一实物盘点组 |
| `round_no` | `INT` | `1` | 盘点轮次 |
| `group_qty` | `DECIMAL(18,6)` | `NULL` | 本组实盘总量 |
| `loss_qty` | `DECIMAL(18,6)` | `NULL` | 来源分摊盘亏量 |
| `stock_area` | `DECIMAL(18,6)` | `NULL` | 账面面积 |
| `count_area` | `DECIMAL(18,6)` | `NULL` | 实盘面积 |
| `area_unit` | `CHAR(3)` | `NULL` | 面积单位代码 → [`b_unit`](./basedata.md#b-unit) |
| `recount_id` | `CHAR(32)` | `NULL` | 复盘关联单 → [`w_locner_count`](./internal.md#w-locner-count) |
| `request_key` | `VARCHAR(160)` | `NULL` | 登记执行键 |
| `request_hash` | `CHAR(64)` | `NULL` | 登记请求摘要 |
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
| 普通 | `idx_locner_count_group` | `locner_count_id, count_group_id, deleted` |
| 有效记录唯一 | `uk_count_balance_deleted` | `locner_count_id, stock_item_id, deleted` |
| 普通 | `idx_w_locner_count_item_position` | `locner_count_id, deleted, ware_bin_id` |
| 普通 | `idx_w_locner_count_item_stock` | `stock_item_id, deleted` |
| 普通 | `idx_w_locner_count_item_org` | `sys_org_code, deleted, create_time` |

## 库存冻结表 · `w_locner_frozen` {#w-locner-frozen}

一次同仓、同一原因的冻结操作。

执行后汇总原始冻结值。依据各行累计解冻量判断部分或全部解冻。盘点冻结只允许对应盘点流程释放。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locner_frozen_id` | `CHAR(32)` | 无 | 库存冻结主键 |
| `locner_frozen_no` | `VARCHAR(80)` | `NULL` | 冻结单号 |
| `locner_frozen_type` | `VARCHAR(30)` | `NULL` | 库存冻结类型代码 · [LocnerFrozenTypeEnum](./enums.md#locner-frozen-type) |
| `locner_frozen_status` | `TINYINT` | `NULL` | 库存冻结状态 · [LocnerFrozenStatusEnum](./enums.md#locner-frozen-status) |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `locner_count_id` | `CHAR(32)` | `NULL` | 专属盘点单主键 → [`w_locner_count`](./internal.md#w-locner-count) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `shipper_id` | `CHAR(32)` | `NULL` | 货主主键 → [`b_customer`](./basedata.md#b-customer) |
| `supplier_id` | `CHAR(32)` | `NULL` | 供应商主键 → [`b_customer`](./basedata.md#b-customer) |
| `frozen_piece` | `DECIMAL(18,6)` | `NULL` | 原始冻结件数 |
| `frozen_qty` | `DECIMAL(18,6)` | `NULL` | 原始冻结数量 |
| `frozen_volume` | `DECIMAL(18,6)` | `NULL` | 原始冻结体积 |
| `frozen_net_weight` | `DECIMAL(18,6)` | `NULL` | 原始冻结净重 |
| `frozen_gross_weight` | `DECIMAL(18,6)` | `NULL` | 原始冻结毛重 |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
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
| 普通 | `idx_locner_frozen_count` | `locner_count_id, deleted` |
| 永久唯一 | `uk_locner_frozen_no` | `locner_frozen_no` |
| 普通 | `idx_w_locner_frozen_warehouse` | `warehouse_id, locner_frozen_status, deleted, create_time` |
| 普通 | `idx_w_locner_frozen_client` | `entruster_id, shipper_id, deleted, create_time` |
| 普通 | `idx_w_locner_frozen_org` | `sys_org_code, deleted, create_time` |

## 库存冻结明细表 · `w_locner_frozen_item` {#w-locner-frozen-item}

一张冻结单对一行库存的冻结及累计释放。

冻结时检查可用量。解冻只能释放该行余量，更新累计解冻量及最近执行人。每次释放保留独立库存事件。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locner_frozen_item_id` | `CHAR(32)` | 无 | 库存冻结明细主键 |
| `locner_frozen_id` | `CHAR(32)` | `NULL` | 库存冻结主键 → [`w_locner_frozen`](#w-locner-frozen) |
| `locner_frozen_status` | `TINYINT` | `NULL` | 库存冻结状态 · [LocnerFrozenStatusEnum](./enums.md#locner-frozen-status) |
| `stock_item_id` | `CHAR(32)` | `NULL` | 库存明细主键 → [`w_stock_item`](./stock.md#w-stock-item) |
| `ware_bin_id` | `CHAR(32)` | `NULL` | 库位主键 → [`b_ware_bin`](./basedata.md#b-ware-bin) |
| `ware_bin_code` | `VARCHAR(50)` | `NULL` | 库位代码 |
| `pallet_no` | `VARCHAR(50)` | `NULL` | 托盘号 |
| `frozen_piece` | `DECIMAL(18,6)` | `NULL` | 原始冻结件数 |
| `frozen_qty` | `DECIMAL(18,6)` | `NULL` | 原始冻结数量 |
| `frozen_volume` | `DECIMAL(18,6)` | `NULL` | 原始冻结体积 |
| `frozen_net_weight` | `DECIMAL(18,6)` | `NULL` | 原始冻结净重 |
| `frozen_gross_weight` | `DECIMAL(18,6)` | `NULL` | 原始冻结毛重 |
| `unfrozen_qty` | `DECIMAL(18,6)` | `NULL` | 累计解冻数量 |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `frozen_id` | `CHAR(32)` | `NULL` | 冻结人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `frozen_time` | `DATETIME(3)` | `NULL` | 冻结时间 |
| `unfrozen_id` | `CHAR(32)` | `NULL` | 最近解冻人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `unfrozen_time` | `DATETIME(3)` | `NULL` | 最近解冻时间 |
| `item_ext_json` | `JSON` | `NULL` | 明细扩展JSON |
| `unfrozen_reason` | `VARCHAR(500)` | `NULL` | 最近解冻原因 |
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
| 有效记录唯一 | `uk_frozen_balance_deleted` | `locner_frozen_id, stock_item_id, deleted` |
| 普通 | `idx_w_locner_frozen_item_stock` | `stock_item_id, deleted, locner_frozen_status` |
| 普通 | `idx_w_locner_frozen_item_org` | `sys_org_code, deleted, create_time` |

- `chk_frozen_release` 要求 `unfrozen_qty BETWEEN 0 AND frozen_qty`。
