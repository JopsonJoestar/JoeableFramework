# ECWMS 数据库设计

> V1.4 · [Website](../architecture/index.md) 已接入 [ECWMS 业务枚举](./enums.md)和字典选项。已接入[开仓资料的 18 张表](./basedata.md)、[作业规则 6 张表](./rule.md)、[入库 8 张表](./inbound.md)、[库存 5 张表](./stock.md)、[库内作业 6 张表](./internal.md)、[出库 10 张表](./outbound.md)和[费用 8 张表](./cost.md)，共 61 张。[本地 Compose 首装](../deployment/docker.md#首个管理员)在空数据卷中执行完整脚本。应用启动和字典同步均不会执行建表脚本。

61 张业务表由 24 张基础资料及规则表、29 张仓储表和 8 张合同费用表组成。一次确认收货建立库存来源，分配、拣货和复核保留可追溯的占用关系，装车确认完成出库。仓租可按同一批库存事件还原每日计费依据。

## 从问题定位数据

| 要查的问题 | 先看哪里 |
| --- | --- |
| 当前有多少可分配库存，谁占用了余量 | [库存明细和占用](./stock.md#w-stock-item) |
| 一批货经哪些库位，何时完成出库 | [库存变动明细](./stock.md#w-stock-event-item) 和 [装车明细](./outbound.md#w-locout-load-item) |
| 一次收货分了几次上架 | [登记、上架计划与执行](./inbound.md#w-locin-job-act-item) |
| 为什么客户账单上的数量与日末数不同 | [每日仓租依据](./cost.md#f-cost-rent-day) 和 [取价快照](./cost.md#f-cost-item-rate) |
| 业务字段应保存什么编码 | [枚举与取值](./enums.md)、[基础资料](./basedata.md) |

## 使用建表脚本

仓库内的 `joeable-logical-modules/joeable-logical-ecwms/_database/joeable-ecwms-schema.sql` 是完整建表定义。使用 MySQL 8.4，脚本只设置连接字符集并创建新表。执行方选择目标库，预先检查同名对象。重复执行会遇到同名表，不能用来升级既有业务库。

沿用 [Admin 数据模型](../../admin/architecture/data-model.md) 的组织、用户、字典与文件。业务设计未调整 [Docker 初始化过程](../deployment/docker.md)，没有附带基础数据、初始化账号或历史数据迁移。接入前需单独核对海关代码表、组织授权和内置字典。

[表结构与字段约定](./conventions.md) · [总体与分模块关系图](./relationship.md)

## 表目录

| 模块 | 表数 | 字段数 | 业务表 |
| --- | ---: | ---: | --- |
| [基础资料](./basedata.md) | 18 | 330 | [`b_unit`](./basedata.md#b-unit)、[`b_country`](./basedata.md#b-country)、[`b_currency`](./basedata.md#b-currency)、[`b_customer`](./basedata.md#b-customer)、[`b_customer_role`](./basedata.md#b-customer-role)、[`b_customer_relation`](./basedata.md#b-customer-relation)、[`b_customer_contact`](./basedata.md#b-customer-contact)、[`b_customer_bank`](./basedata.md#b-customer-bank)、[`b_vehicle`](./basedata.md#b-vehicle)、[`b_warehouse`](./basedata.md#b-warehouse)、[`b_warehouse_entruster`](./basedata.md#b-warehouse-entruster)、[`b_ware_zone`](./basedata.md#b-ware-zone)、[`b_ware_bin`](./basedata.md#b-ware-bin)、[`b_pack`](./basedata.md#b-pack)、[`b_sku`](./basedata.md#b-sku)、[`b_sku_pack`](./basedata.md#b-sku-pack)、[`b_sku_barcode`](./basedata.md#b-sku-barcode)、[`b_ext_field_config`](./basedata.md#b-ext-field-config) |
| [作业规则](./rule.md) | 6 | 88 | [`b_put_rule`](./rule.md#b-put-rule)、[`b_put_rule_item`](./rule.md#b-put-rule-item)、[`b_pick_rule`](./rule.md#b-pick-rule)、[`b_pick_rule_item`](./rule.md#b-pick-rule-item)、[`b_wave_rule`](./rule.md#b-wave-rule)、[`b_wave_rule_item`](./rule.md#b-wave-rule-item) |
| [入库管理](./inbound.md) | 8 | 335 | [`w_locin_order`](./inbound.md#w-locin-order)、[`w_locin_order_item`](./inbound.md#w-locin-order-item)、[`w_locin_job`](./inbound.md#w-locin-job)、[`w_locin_job_attachment`](./inbound.md#w-locin-job-attachment)、[`w_locin_job_task_item`](./inbound.md#w-locin-job-task-item)、[`w_locin_job_act_item`](./inbound.md#w-locin-job-act-item)、[`w_locin_job_plan_item`](./inbound.md#w-locin-job-plan-item)、[`w_locin_job_put_item`](./inbound.md#w-locin-job-put-item) |
| [库存管理](./stock.md) | 5 | 140 | [`w_stock_origin`](./stock.md#w-stock-origin)、[`w_stock_item`](./stock.md#w-stock-item)、[`w_stock_used`](./stock.md#w-stock-used)、[`w_stock_event`](./stock.md#w-stock-event)、[`w_stock_event_item`](./stock.md#w-stock-event-item) |
| [库内管理](./internal.md) | 6 | 223 | [`w_locner_move`](./internal.md#w-locner-move)、[`w_locner_move_item`](./internal.md#w-locner-move-item)、[`w_locner_count`](./internal.md#w-locner-count)、[`w_locner_count_item`](./internal.md#w-locner-count-item)、[`w_locner_frozen`](./internal.md#w-locner-frozen)、[`w_locner_frozen_item`](./internal.md#w-locner-frozen-item) |
| [出库及装车](./outbound.md) | 10 | 457 | [`w_locout_order`](./outbound.md#w-locout-order)、[`w_locout_order_item`](./outbound.md#w-locout-order-item)、[`w_locout_job_wave`](./outbound.md#w-locout-job-wave)、[`w_locout_job`](./outbound.md#w-locout-job)、[`w_locout_job_attachment`](./outbound.md#w-locout-job-attachment)、[`w_locout_job_task_item`](./outbound.md#w-locout-job-task-item)、[`w_locout_job_pick_item`](./outbound.md#w-locout-job-pick-item)、[`w_locout_job_review_item`](./outbound.md#w-locout-job-review-item)、[`w_locout_load`](./outbound.md#w-locout-load)、[`w_locout_load_item`](./outbound.md#w-locout-load-item) |
| [费用管理](./cost.md) | 8 | 228 | [`f_cost_contract`](./cost.md#f-cost-contract)、[`f_cost_contract_rate`](./cost.md#f-cost-contract-rate)、[`f_cost_rate`](./cost.md#f-cost-rate)、[`f_cost_rate_range`](./cost.md#f-cost-rate-range)、[`f_cost_rent_day`](./cost.md#f-cost-rent-day)、[`f_cost`](./cost.md#f-cost)、[`f_cost_item`](./cost.md#f-cost-item)、[`f_cost_item_rate`](./cost.md#f-cost-item-rate) |

## 分期接入

1. 业务枚举与字典、计量单位、国别和币别管理已接入。
2. 已接入客户及关系、仓库与货位、商品包装、条码、扩展配置以及三类作业规则维护与试算。
3. 已接入[入库订单、收货、上架与库存查询](../development/inbound.md)，[手持端](../mobile/index.md)与 Web 共享过账事务。
4. 已接入[库内作业](../development/internal.md)，包含移仓、盘点、冻结、解冻及 PDA 综合查询。
5. 已接入[出库订单、按明细分配、波次拣货、复核和装车](../development/outbound.md)。
6. 安装费用表，核对[合同、按作业计费、仓租与差额调整](../development/cost.md)。
