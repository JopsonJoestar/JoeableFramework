# ECWMS 实体关系图

从仓库、商品和客户资料出发，依次查看作业、库存与结算。总图聚焦主线，分图共同覆盖 [61 张业务表](./index.md#表目录)。为便于阅读，图中只绘制主要关联。公共审计列、组织归属和其他引用以各表字段字典为准。

框内依次为中文名称、表名和主键。箭头从被引用表指向持有引用列的表，`1:N` 表示最多关联多行，`1:1` 表示最多关联一行。绿色框突出本图的主要对象。箭头描述数据关系，业务执行顺序见各模块说明。

## 全库主线 {#overview}

按仓库追踪收货、库存、装车和结算。库存事件由多种业务触发，动态来源见[业务来源对照](./conventions.md#source)。每日依据只在峰值由当日事件产生时关联峰值事件。

![全库主线实体关系图](./er-overview.svg)

::: details 展开关联列，跳转到对应的字段定义

| 被引用表 | 引用表 | 引用列 | 每条来源可关联 |
| --- | --- | --- | --- |
| [`b_warehouse`](./basedata.md#b-warehouse) | [`w_locout_order`](./outbound.md#w-locout-order) | `warehouse_id` | 多条 |
| [`w_locout_order`](./outbound.md#w-locout-order) | [`w_locout_job`](./outbound.md#w-locout-job) | `locout_order_id` | 多条 |
| [`b_warehouse`](./basedata.md#b-warehouse) | [`w_locin_job`](./inbound.md#w-locin-job) | `warehouse_id` | 多条 |
| [`w_locout_job`](./outbound.md#w-locout-job) | [`w_locout_job_pick_item`](./outbound.md#w-locout-job-pick-item) | `locout_job_id` | 多条 |
| [`w_locin_job`](./inbound.md#w-locin-job) | [`w_locin_job_act_item`](./inbound.md#w-locin-job-act-item) | `locin_job_id` | 多条 |
| [`w_locin_job_act_item`](./inbound.md#w-locin-job-act-item) | [`w_stock_origin`](./stock.md#w-stock-origin) | `locin_job_act_item_id` | 0 或 1 |
| [`w_stock_origin`](./stock.md#w-stock-origin) | [`w_stock_item`](./stock.md#w-stock-item) | `stock_origin_id` | 多条 |
| [`w_stock_item`](./stock.md#w-stock-item) | [`w_locout_job_pick_item`](./outbound.md#w-locout-job-pick-item) | `stock_item_id` | 多条 |
| [`w_locout_job_pick_item`](./outbound.md#w-locout-job-pick-item) | [`w_locout_load_item`](./outbound.md#w-locout-load-item) | `locout_job_pick_item_id` | 多条 |
| [`w_locout_load_item`](./outbound.md#w-locout-load-item) | [`f_cost_item`](./cost.md#f-cost-item) | `locout_load_item_id` | 多条 |
| [`w_stock_origin`](./stock.md#w-stock-origin) | [`w_stock_event_item`](./stock.md#w-stock-event-item) | `stock_origin_id` | 多条 |
| [`w_stock_event`](./stock.md#w-stock-event) | [`w_stock_event_item`](./stock.md#w-stock-event-item) | `stock_event_id` | 多条 |
| [`w_stock_event`](./stock.md#w-stock-event) | [`f_cost_rent_day`](./cost.md#f-cost-rent-day) | `peak_event_id` | 多条 |
| [`f_cost_contract_rate`](./cost.md#f-cost-contract-rate) | [`f_cost_rent_day`](./cost.md#f-cost-rent-day) | `cost_contract_rate_id` | 多条 |
| [`f_cost_rate`](./cost.md#f-cost-rate) | [`f_cost_contract_rate`](./cost.md#f-cost-contract-rate) | `cost_rate_id` | 多条 |

:::

## 客户与账户 {#basedata}

客户能同时承担多个角色。客户关系中的委托人和关联方都引用客户主键。银行账户按客户与结算币别维护。

![客户与账户实体关系图](./er-basedata.svg)

::: details 展开关联列，跳转到对应的字段定义

| 被引用表 | 引用表 | 引用列 | 每条来源可关联 |
| --- | --- | --- | --- |
| [`b_customer`](./basedata.md#b-customer) | [`b_customer_contact`](./basedata.md#b-customer-contact) | `customer_id` | 多条 |
| [`b_customer`](./basedata.md#b-customer) | [`b_customer_role`](./basedata.md#b-customer-role) | `customer_id` | 多条 |
| [`b_customer`](./basedata.md#b-customer) | [`b_customer_relation`](./basedata.md#b-customer-relation) | `customer_id` | 多条 |
| [`b_customer`](./basedata.md#b-customer) | [`b_customer_bank`](./basedata.md#b-customer-bank) | `customer_id` | 多条 |
| [`b_currency`](./basedata.md#b-currency) | [`b_customer_bank`](./basedata.md#b-customer-bank) | `currency_code` | 多条 |

:::

## 仓库与服务范围 {#facilities}

库位属于一个库区和一座仓库。仓库与委托人通过服务关系限定可选范围。计量单位按代码引用，车辆和库位可使用相同重量单位。

![仓库与服务范围实体关系图](./er-facilities.svg)

::: details 展开关联列，跳转到对应的字段定义

| 被引用表 | 引用表 | 引用列 | 每条来源可关联 |
| --- | --- | --- | --- |
| [`b_warehouse`](./basedata.md#b-warehouse) | [`b_warehouse_entruster`](./basedata.md#b-warehouse-entruster) | `warehouse_id` | 多条 |
| [`b_customer`](./basedata.md#b-customer) | [`b_warehouse_entruster`](./basedata.md#b-warehouse-entruster) | `entruster_id` | 多条 |
| [`b_customer`](./basedata.md#b-customer) | [`b_ext_field_config`](./basedata.md#b-ext-field-config) | `entruster_id` | 多条 |
| [`b_warehouse`](./basedata.md#b-warehouse) | [`b_ware_zone`](./basedata.md#b-ware-zone) | `warehouse_id` | 多条 |
| [`b_ware_zone`](./basedata.md#b-ware-zone) | [`b_ware_bin`](./basedata.md#b-ware-bin) | `ware_zone_id` | 多条 |
| [`b_unit`](./basedata.md#b-unit) | [`b_ware_bin`](./basedata.md#b-ware-bin) | `weight_unit` | 多条 |
| [`b_unit`](./basedata.md#b-unit) | [`b_vehicle`](./basedata.md#b-vehicle) | `weight_unit` | 多条 |

:::

## 商品与包装 {#goods}

商品下的默认包装和可以使用的包装分开表示。条码指向确定的商品包装及层级。默认产地来源于国别表。

![商品与包装实体关系图](./er-goods.svg)

::: details 展开关联列，跳转到对应的字段定义

| 被引用表 | 引用表 | 引用列 | 每条来源可关联 |
| --- | --- | --- | --- |
| [`b_unit`](./basedata.md#b-unit) | [`b_pack`](./basedata.md#b-pack) | `main_unit` | 多条 |
| [`b_country`](./basedata.md#b-country) | [`b_sku`](./basedata.md#b-sku) | `country_code` | 多条 |
| [`b_customer`](./basedata.md#b-customer) | [`b_sku`](./basedata.md#b-sku) | `entruster_id` | 多条 |
| [`b_pack`](./basedata.md#b-pack) | [`b_sku_pack`](./basedata.md#b-sku-pack) | `pack_id` | 多条 |
| [`b_sku`](./basedata.md#b-sku) | [`b_sku_pack`](./basedata.md#b-sku-pack) | `sku_id` | 多条 |
| [`b_sku_pack`](./basedata.md#b-sku-pack) | [`b_sku_barcode`](./basedata.md#b-sku-barcode) | `sku_pack_id` | 多条 |

:::

## 作业规则 {#rule}

三类规则均由主表和有序步骤组成，分别被上架计划、拣货明细或波次引用。右列保存实际执行所依据的规则快照。

![作业规则实体关系图](./er-rule.svg)

::: details 展开关联列，跳转到对应的字段定义

| 被引用表 | 引用表 | 引用列 | 每条来源可关联 |
| --- | --- | --- | --- |
| [`b_put_rule`](./rule.md#b-put-rule) | [`b_put_rule_item`](./rule.md#b-put-rule-item) | `put_rule_id` | 多条 |
| [`b_put_rule`](./rule.md#b-put-rule) | [`w_locin_job_plan_item`](./inbound.md#w-locin-job-plan-item) | `put_rule_id` | 多条 |
| [`b_pick_rule`](./rule.md#b-pick-rule) | [`b_pick_rule_item`](./rule.md#b-pick-rule-item) | `pick_rule_id` | 多条 |
| [`b_pick_rule`](./rule.md#b-pick-rule) | [`w_locout_job_pick_item`](./outbound.md#w-locout-job-pick-item) | `pick_rule_id` | 多条 |
| [`b_wave_rule`](./rule.md#b-wave-rule) | [`b_wave_rule_item`](./rule.md#b-wave-rule-item) | `wave_rule_id` | 多条 |
| [`b_wave_rule`](./rule.md#b-wave-rule) | [`w_locout_job_wave`](./outbound.md#w-locout-job-wave) | `wave_rule_id` | 多条 |

:::

## 入库与上架 {#inbound}

从订单下达作业时保留订单和行级关联。同次收货按任务和实收属性建立来源，正品和残次品按余额分行。上架计划指向具体待上架行，一个来源可以多次上架。计划推荐库位与实际目标库位分别记录。

![入库与上架实体关系图](./er-inbound.svg)

::: details 展开关联列，跳转到对应的字段定义

| 被引用表 | 引用表 | 引用列 | 每条来源可关联 |
| --- | --- | --- | --- |
| [`w_locin_job`](./inbound.md#w-locin-job) | [`w_locin_job_attachment`](./inbound.md#w-locin-job-attachment) | `locin_job_id` | 多条 |
| [`w_locin_order`](./inbound.md#w-locin-order) | [`w_locin_job`](./inbound.md#w-locin-job) | `locin_order_id` | 多条 |
| [`w_locin_order`](./inbound.md#w-locin-order) | [`w_locin_order_item`](./inbound.md#w-locin-order-item) | `locin_order_id` | 多条 |
| [`w_locin_job`](./inbound.md#w-locin-job) | [`w_locin_job_task_item`](./inbound.md#w-locin-job-task-item) | `locin_job_id` | 多条 |
| [`w_locin_order_item`](./inbound.md#w-locin-order-item) | [`w_locin_job_task_item`](./inbound.md#w-locin-job-task-item) | `locin_order_item_id` | 多条 |
| [`w_locin_job_task_item`](./inbound.md#w-locin-job-task-item) | [`w_locin_job_act_item`](./inbound.md#w-locin-job-act-item) | `locin_job_task_item_id` | 多条 |
| [`w_locin_job_act_item`](./inbound.md#w-locin-job-act-item) | [`w_stock_origin`](./stock.md#w-stock-origin) | `locin_job_act_item_id` | 0 或 1 |
| [`w_locin_job_act_item`](./inbound.md#w-locin-job-act-item) | [`w_locin_job_plan_item`](./inbound.md#w-locin-job-plan-item) | `locin_job_act_item_id` | 多条 |
| [`w_stock_origin`](./stock.md#w-stock-origin) | [`w_stock_item`](./stock.md#w-stock-item) | `stock_origin_id` | 多条 |
| [`b_ware_bin`](./basedata.md#b-ware-bin) | [`w_locin_job_act_item`](./inbound.md#w-locin-job-act-item) | `ware_bin_id` | 多条 |
| [`b_ware_bin`](./basedata.md#b-ware-bin) | [`w_locin_job_put_item`](./inbound.md#w-locin-job-put-item) | `ware_bin_id` | 多条 |
| [`w_stock_item`](./stock.md#w-stock-item) | [`w_locin_job_plan_item`](./inbound.md#w-locin-job-plan-item) | `source_stock_item_id` | 多条 |
| [`w_locin_job_plan_item`](./inbound.md#w-locin-job-plan-item) | [`w_locin_job_put_item`](./inbound.md#w-locin-job-put-item) | `locin_job_plan_item_id` | 多条 |

:::

## 库存与占用 {#stock}

库存来源只接受收货或盘盈中的一种。一条占用必须且只能关联移仓明细或出库任务。一个出库任务可占用多条库存，一行库存可以同时服务多个任务。同一次事件的变动行按实际余额拆开。

![库存与占用实体关系图](./er-stock.svg)

::: details 展开关联列，跳转到对应的字段定义

| 被引用表 | 引用表 | 引用列 | 每条来源可关联 |
| --- | --- | --- | --- |
| [`w_locin_job_act_item`](./inbound.md#w-locin-job-act-item) | [`w_stock_origin`](./stock.md#w-stock-origin) | `locin_job_act_item_id` | 0 或 1 |
| [`w_locner_count_item`](./internal.md#w-locner-count-item) | [`w_stock_origin`](./stock.md#w-stock-origin) | `locner_count_item_id` | 0 或 1 |
| [`w_stock_origin`](./stock.md#w-stock-origin) | [`w_stock_item`](./stock.md#w-stock-item) | `stock_origin_id` | 多条 |
| [`b_ware_bin`](./basedata.md#b-ware-bin) | [`w_stock_item`](./stock.md#w-stock-item) | `ware_bin_id` | 多条 |
| [`w_stock_item`](./stock.md#w-stock-item) | [`w_stock_event_item`](./stock.md#w-stock-event-item) | `stock_item_id` | 多条 |
| [`w_stock_event`](./stock.md#w-stock-event) | [`w_stock_event_item`](./stock.md#w-stock-event-item) | `stock_event_id` | 多条 |
| [`w_locner_move_item`](./internal.md#w-locner-move-item) | [`w_stock_used`](./stock.md#w-stock-used) | `locner_move_item_id` | 多条 |
| [`w_locout_job_task_item`](./outbound.md#w-locout-job-task-item) | [`w_stock_used`](./stock.md#w-stock-used) | `locout_job_task_item_id` | 多条 |
| [`w_stock_item`](./stock.md#w-stock-item) | [`w_stock_used`](./stock.md#w-stock-used) | `stock_item_id` | 多条 |

:::

## 库内操作 {#internal}

三类明细都能定位库存。无账面行的盘盈在确认时新建来源。移仓的目标库存通过配对流水追踪，解冻只释放本次冻结的余量。

![库内操作实体关系图](./er-internal.svg)

::: details 展开关联列，跳转到对应的字段定义

| 被引用表 | 引用表 | 引用列 | 每条来源可关联 |
| --- | --- | --- | --- |
| [`w_locner_move`](./internal.md#w-locner-move) | [`w_locner_move_item`](./internal.md#w-locner-move-item) | `locner_move_id` | 多条 |
| [`w_stock_item`](./stock.md#w-stock-item) | [`w_locner_move_item`](./internal.md#w-locner-move-item) | `stock_item_id` | 多条 |
| [`w_stock_item`](./stock.md#w-stock-item) | [`w_locner_frozen_item`](./internal.md#w-locner-frozen-item) | `stock_item_id` | 多条 |
| [`w_stock_item`](./stock.md#w-stock-item) | [`w_locner_count_item`](./internal.md#w-locner-count-item) | `stock_item_id` | 多条 |
| [`w_locner_frozen`](./internal.md#w-locner-frozen) | [`w_locner_frozen_item`](./internal.md#w-locner-frozen-item) | `locner_frozen_id` | 多条 |
| [`w_locner_count`](./internal.md#w-locner-count) | [`w_locner_count`](./internal.md#w-locner-count) | `parent_count_id` | 复盘记录 |
| [`w_locner_count`](./internal.md#w-locner-count) | [`w_locner_frozen`](./internal.md#w-locner-frozen) | `locner_count_id` | 盘点专属冻结 |
| [`w_locner_count`](./internal.md#w-locner-count) | [`w_locner_count_item`](./internal.md#w-locner-count-item) | `locner_count_id` | 多条 |

:::

## 出库与装车 {#outbound}

[出库订单明细](./outbound.md#w-locout-order-item)按已审核的作业任务计算下达量。作业单保留所属波次和波次内顺序，每个任务可向多条来源库存分配。分次执行和换来源保留原始拣货行的关联。拣货从来源占用转到目标占用。复核行可分批装车，同仓的多个作业可合并装车。复核与装车之间通过装车明细保留每次实装数量。

![出库与装车实体关系图](./er-outbound.svg)

::: details 展开关联列，跳转到对应的字段定义

| 被引用表 | 引用表 | 引用列 | 每条来源可关联 |
| --- | --- | --- | --- |
| [`w_locout_job_wave`](./outbound.md#w-locout-job-wave) | [`w_locout_job`](./outbound.md#w-locout-job) | `locout_job_wave_id` | 多条 |
| [`w_locout_job`](./outbound.md#w-locout-job) | [`w_locout_job_attachment`](./outbound.md#w-locout-job-attachment) | `locout_job_id` | 多条 |
| [`w_locout_order`](./outbound.md#w-locout-order) | [`w_locout_job`](./outbound.md#w-locout-job) | `locout_order_id` | 多条 |
| [`w_locout_job`](./outbound.md#w-locout-job) | [`w_locout_job_task_item`](./outbound.md#w-locout-job-task-item) | `locout_job_id` | 多条 |
| [`w_locout_order`](./outbound.md#w-locout-order) | [`w_locout_order_item`](./outbound.md#w-locout-order-item) | `locout_order_id` | 多条 |
| [`w_locout_order_item`](./outbound.md#w-locout-order-item) | [`w_locout_job_task_item`](./outbound.md#w-locout-job-task-item) | `locout_order_item_id` | 多条 |
| [`w_locout_job_task_item`](./outbound.md#w-locout-job-task-item) | [`w_locout_job_pick_item`](./outbound.md#w-locout-job-pick-item) | `locout_job_task_item_id` | 多条 |
| [`w_stock_used`](./stock.md#w-stock-used) | [`w_locout_job_pick_item`](./outbound.md#w-locout-job-pick-item) | `target_stock_used_id` | 多条 |
| [`w_locout_job_pick_item`](./outbound.md#w-locout-job-pick-item) | [`w_locout_job_review_item`](./outbound.md#w-locout-job-review-item) | `locout_job_pick_item_id` | 多条 |
| [`w_locout_job_review_item`](./outbound.md#w-locout-job-review-item) | [`w_locout_load_item`](./outbound.md#w-locout-load-item) | `locout_job_review_item_id` | 多条 |
| [`w_locout_load`](./outbound.md#w-locout-load) | [`w_locout_load_item`](./outbound.md#w-locout-load-item) | `locout_load_id` | 多条 |
| [`b_vehicle`](./basedata.md#b-vehicle) | [`w_locout_load`](./outbound.md#w-locout-load) | `vehicle_id` | 多条 |

:::

## 合同、日租与费用 {#cost}

合同通过适用关系选择费率。差额单关联原单，调整行指向原费用行。同一计费事实的多次重算通过前一版明细形成版本链。日租和作业费分别追溯至日依据或业务行。每条费用明细最多关联一份取价快照。使用约定金额的手工行也保存合同和金额依据，费率主键留空。

![合同、日租与费用实体关系图](./er-cost.svg)

::: details 展开关联列，跳转到对应的字段定义

| 被引用表 | 引用表 | 引用列 | 每条来源可关联 |
| --- | --- | --- | --- |
| [`f_cost_contract`](./cost.md#f-cost-contract) | [`f_cost_contract_rate`](./cost.md#f-cost-contract-rate) | `cost_contract_id` | 多条 |
| [`f_cost_rate`](./cost.md#f-cost-rate) | [`f_cost_contract_rate`](./cost.md#f-cost-contract-rate) | `cost_rate_id` | 多条 |
| [`f_cost_contract`](./cost.md#f-cost-contract) | [`f_cost`](./cost.md#f-cost) | `cost_contract_id` | 多条 |
| [`f_cost_contract_rate`](./cost.md#f-cost-contract-rate) | [`f_cost_rent_day`](./cost.md#f-cost-rent-day) | `cost_contract_rate_id` | 多条 |
| [`f_cost_rate`](./cost.md#f-cost-rate) | [`f_cost_rate_range`](./cost.md#f-cost-rate-range) | `cost_rate_id` | 多条 |
| [`f_cost_contract_rate`](./cost.md#f-cost-contract-rate) | [`f_cost_item`](./cost.md#f-cost-item) | `cost_contract_rate_id` | 多条 |
| [`f_cost_rate`](./cost.md#f-cost-rate) | [`f_cost_item_rate`](./cost.md#f-cost-item-rate) | `cost_rate_id` | 多条 |
| [`f_cost_rent_day`](./cost.md#f-cost-rent-day) | [`f_cost_item`](./cost.md#f-cost-item) | `cost_rent_day_id` | 多条 |
| [`f_cost_item`](./cost.md#f-cost-item) | [`f_cost_item_rate`](./cost.md#f-cost-item-rate) | `cost_item_id` | 0 或 1 |
| [`f_cost`](./cost.md#f-cost) | [`f_cost_item`](./cost.md#f-cost-item) | `cost_id` | 多条 |
| [`f_cost`](./cost.md#f-cost) | [`f_cost`](./cost.md#f-cost) | `original_cost_id` | 多张调整单 |
| [`f_cost_item`](./cost.md#f-cost-item) | [`f_cost_item`](./cost.md#f-cost-item) | `original_item_id` | 多条调整行 |
| [`f_cost_item`](./cost.md#f-cost-item) | [`f_cost_item`](./cost.md#f-cost-item) | `previous_item_id` | 最多一条后继明细 |

:::
