---
pageClass: ecwms-dictionary
---

# 出库及装车字段字典

订单允许拆分作业，同仓多个作业可组波。分配后锁定来源余额，拣货把实物及占用转入复核区。自动复核和打包复核都增加复核明细。快递公司、快递单号、三段码分别保留在订单和作业上。

[出库状态](./enums.md#locout-status) 在作业上按分配、拣货、复核、装车进度推进。装车只接受复核完成或部分装车的作业。[装车挑选方式](./enums.md#load-selection)中，`JOB` 取选中作业全部待装量，`REVIEW` 允许按复核明细分批。确认仅限同一仓库、有效车牌、合法时间及未超出剩余量的明细。按本次件数占剩余件数比例折算主数量、重量、体积及面积，最后一批取全部余量。每次实际扣减数量必须为正。

草稿可以作废。确认时按单锁定并重查，禁止直接作废已确认单。装车单及明细确认即为 70。复核、拣货、任务、作业按有效实装量分别更新为 65 或 70。作业全部完成后取最后装车时间，库存流出和仓租按每一次实际装车时间确认。

[出库事务和接口](../development/outbound.md) · [表结构约定](./conventions.md) · [查看关系图](./relationship.md#outbound) · [全部业务表](./index.md)

## 出库订单表 · `w_locout_order` {#w-locout-order}

一个仓库向一个委托人承接的一张出库订单，可以分成多次作业。

审核后按剩余需求下达。作业审核后才计入订单下达量，装车不改变订单状态。客户单号只作追溯，内部订单号永久唯一。平台、清单、快递和收货地址在下达时复制到作业单，实际运单以作业为准。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locout_order_id` | `CHAR(32)` | 无 | 出库订单主键 |
| `locout_order_no` | `VARCHAR(80)` | `NULL` | 出库订单号 |
| `customer_order_no` | `VARCHAR(100)` | `NULL` | 客户订单号 |
| `locout_type` | `VARCHAR(30)` | `NULL` | 出库类型 · [LocoutTypeEnum](./enums.md#locout-type) |
| `locout_status` | `TINYINT` | `NULL` | 出库订单下达状态 · [LocoutOrderStatusEnum](./enums.md#locout-order-status) |
| `sending_time` | `DATETIME(3)` | `NULL` | 预计发货时间 |
| `delivering_time` | `DATETIME(3)` | `NULL` | 要求交货时间 |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `bonded` | `BIT(1)` | `NULL` | 是否保税 |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `carrier_id` | `CHAR(32)` | `NULL` | 承运商主键 → [`b_customer`](./basedata.md#b-customer) |
| `carrier_contact_name` | `VARCHAR(100)` | `NULL` | 承运商联系人姓名 |
| `carrier_contact_phone` | `VARCHAR(50)` | `NULL` | 承运商联系人电话 |
| `express_code` | `VARCHAR(30)` | `NULL` | 快递公司代码 |
| `express_no` | `VARCHAR(100)` | `NULL` | 快递号 |
| `express_sorting_code` | `VARCHAR(100)` | `NULL` | 快递单三段码 |
| `platform_code` | `VARCHAR(50)` | `NULL` | 平台代码 |
| `platform_name` | `VARCHAR(100)` | `NULL` | 平台名称 |
| `platform_order_no` | `VARCHAR(100)` | `NULL` | 平台订单号 |
| `customs_invt_no` | `VARCHAR(100)` | `NULL` | 申报清单号 |
| `consignee_id` | `CHAR(32)` | `NULL` | 收货方主键 → [`b_customer`](./basedata.md#b-customer) |
| `consignee_name` | `VARCHAR(255)` | `NULL` | 收货方名称 |
| `consignee_contact_name` | `VARCHAR(100)` | `NULL` | 收货方联系人姓名 |
| `consignee_contact_phone` | `VARCHAR(50)` | `NULL` | 收货方联系人电话 |
| `postal_code` | `VARCHAR(20)` | `NULL` | 邮政编码 |
| `consignee_region_code` | `CHAR(6)` | `NULL` | 收货区县代码 |
| `consignee_province` | `VARCHAR(100)` | `NULL` | 收货省份 |
| `consignee_city` | `VARCHAR(100)` | `NULL` | 收货城市 |
| `consignee_district` | `VARCHAR(100)` | `NULL` | 收货区县 |
| `consignee_address` | `VARCHAR(500)` | `NULL` | 收货方地址 |
| `consignee_country_code` | `CHAR(3)` | `NULL` | 收货目的国代码 → [`b_country`](./basedata.md#b-country).`country_code` |
| `vehicle_no` | `VARCHAR(50)` | `NULL` | 车牌号 |
| `vehicle_type` | `VARCHAR(30)` | `NULL` | 车辆类型 · [VehicleTypeEnum](./enums.md#vehicle-type) |
| `return_locin_order_id` | `CHAR(32)` | `NULL` | 退供应商时的原入库订单 → [`w_locin_order`](./inbound.md#w-locin-order) |
| `return_reason` | `VARCHAR(255)` | `NULL` | 退货原因 |
| `audit_id` | `CHAR(32)` | `NULL` | 审核人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `audit_time` | `DATETIME(3)` | `NULL` | 审核时间 |
| `locout_ext_json` | `JSON` | `NULL` | 出库扩展JSON |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 永久唯一 | `uk_locout_order_no` | `locout_order_no` |
| 普通 | `idx_w_locout_order_ref` | `entruster_id, customer_order_no, deleted` |
| 普通 | `idx_w_locout_order_warehouse` | `warehouse_id, locout_status, deleted, sending_time` |
| 普通 | `idx_w_locout_order_customer` | `entruster_id, locout_status, deleted, create_time` |
| 普通 | `idx_w_locout_order_org` | `sys_org_code, deleted, create_time` |
| 普通 | `idx_w_locout_order_express` | `express_no, deleted` |
| 普通 | `idx_w_locout_order_platform` | `platform_code, platform_order_no, deleted` |
| 普通 | `idx_w_locout_order_declaration` | `customs_invt_no, deleted` |

## 出库订单明细表 · `w_locout_order_item` {#w-locout-order-item}

一张订单的一个行号，明确货主、商品、包装及委托数量。相同商品可按批次分行。

订货时保存商品、包装、价格及扩展快照。批次、托盘或产地未指定时允许按策略选货，货主不得跨用。下达、撤销作业时按行校验剩余量并更新累计任务量。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locout_order_item_id` | `CHAR(32)` | 无 | 出库订单明细主键 |
| `locout_order_id` | `CHAR(32)` | `NULL` | 出库订单主键 → [`w_locout_order`](#w-locout-order) |
| `locout_status` | `TINYINT` | `NULL` | 出库订单明细下达状态 · [LocoutOrderStatusEnum](./enums.md#locout-order-status) |
| `line_no` | `INT` | `NULL` | 行号 |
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
| `pallet_no` | `VARCHAR(50)` | `NULL` | 托盘号 |
| `production_date` | `DATE` | `NULL` | 生产日期 |
| `expiry_date` | `DATE` | `NULL` | 到期日期 |
| `country_code` | `CHAR(3)` | `NULL` | 实际原产国代码 → [`b_country`](./basedata.md#b-country).`country_code` |
| `qc_status` | `VARCHAR(30)` | `NULL` | 质检状态代码 · [QcStatusEnum](./enums.md#qc-status) |
| `order_piece` | `DECIMAL(18,6)` | `NULL` | 订单件数 |
| `order_qty` | `DECIMAL(18,6)` | `NULL` | 订单数量 |
| `order_volume` | `DECIMAL(18,6)` | `NULL` | 订单体积 |
| `order_net_weight` | `DECIMAL(18,6)` | `NULL` | 订单净重 |
| `order_gross_weight` | `DECIMAL(18,6)` | `NULL` | 订单毛重 |
| `task_piece` | `DECIMAL(18,6)` | `NULL` | 累计任务件数 |
| `task_qty` | `DECIMAL(18,6)` | `NULL` | 累计任务数量 |
| `task_volume` | `DECIMAL(18,6)` | `NULL` | 累计任务体积 |
| `task_net_weight` | `DECIMAL(18,6)` | `NULL` | 累计任务净重 |
| `task_gross_weight` | `DECIMAL(18,6)` | `NULL` | 累计任务毛重 |
| `pack_id` | `CHAR(32)` | `NULL` | 包装主键 → [`b_pack`](./basedata.md#b-pack) |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `pack_snapshot` | `JSON` | `NULL` | 包装层级及单位换算快照 |
| `price` | `DECIMAL(18,6)` | `NULL` | 单价 |
| `currency_code` | `CHAR(3)` | `NULL` | 币别代码 → [`b_currency`](./basedata.md#b-currency).`currency_code` |
| `total_amount` | `DECIMAL(20,6)` | `NULL` | 总金额 |
| `sku_ext_json` | `JSON` | `NULL` | 商品扩展快照 |
| `item_ext_json` | `JSON` | `NULL` | 明细扩展JSON |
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
| 有效记录唯一 | `uk_locout_order_line_deleted` | `locout_order_id, line_no, deleted` |
| 普通 | `idx_w_locout_order_item_sku` | `sku_id, batch_no, deleted` |
| 普通 | `idx_w_locout_order_item_owner` | `entruster_id, shipper_id, deleted` |
| 普通 | `idx_w_locout_order_item_org` | `sys_org_code, deleted, create_time` |

## 出库作业波次表 · `w_locout_job_wave` {#w-locout-job-wave}

一次组波结果，归属单一仓库。

只接纳整单足额分配且未拣货的作业。保存分组和排序依据，成员按作业的波次外键及顺序确定。取消未开拣波次只解除成员关联。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locout_job_wave_id` | `CHAR(32)` | 无 | 出库作业波次主键 |
| `locout_job_wave_no` | `VARCHAR(80)` | `NULL` | 出库作业波次号 |
| `wave_rule_id` | `CHAR(32)` | `NULL` | 波次规则主键 → [`b_wave_rule`](./rule.md#b-wave-rule) |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `carrier_id` | `CHAR(32)` | `NULL` | 承运商主键 → [`b_customer`](./basedata.md#b-customer) |
| `bonded` | `BIT(1)` | `NULL` | 是否保税 |
| `wave_status` | `TINYINT` | `NULL` | 拣货波次状态 · [WaveStatusEnum](./enums.md#wave-status) |
| `start_id` | `CHAR(32)` | `NULL` | 开始拣货人主键 |
| `start_time` | `DATETIME(3)` | `NULL` | 开始拣货时间 |
| `finish_id` | `CHAR(32)` | `NULL` | 完成拣货人主键 |
| `finish_time` | `DATETIME(3)` | `NULL` | 完成拣货时间 |
| `cancel_id` | `CHAR(32)` | `NULL` | 取消人主键 |
| `cancel_time` | `DATETIME(3)` | `NULL` | 取消时间 |
| `cancel_reason` | `VARCHAR(500)` | `NULL` | 取消原因 |
| `order_create_start_time` | `DATETIME(3)` | `NULL` | 订单创建时间起 |
| `order_create_end_time` | `DATETIME(3)` | `NULL` | 订单创建时间止 |
| `max_order_count` | `INT` | `NULL` | 最大订单数量 |
| `rule_snapshot` | `JSON` | `NULL` | 组波规则和参数快照 |
| `audit_id` | `CHAR(32)` | `NULL` | 审核人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `audit_time` | `DATETIME(3)` | `NULL` | 审核时间 |
| `pick_list_print_count` | `INT` | `NULL` | 拣货单打印次数 |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 普通 | `idx_w_locout_job_wave_status` | `warehouse_id, wave_status, deleted, create_time` |
| 永久唯一 | `uk_locout_job_wave_no` | `locout_job_wave_no` |
| 普通 | `idx_w_locout_job_wave_warehouse` | `warehouse_id, deleted, create_time` |
| 普通 | `idx_w_locout_job_wave_rule` | `wave_rule_id, deleted` |
| 普通 | `idx_w_locout_job_wave_org` | `sys_org_code, deleted, create_time` |

## 出库作业单表 · `w_locout_job` {#w-locout-job}

一次出库作业，可以直接建单或关联一张订单。同一来源订单允许分批执行。

保存后锁定来源方式。审核时核对仓库、委托人和剩余订单量。波次可以为空。装车完成时取各确认装车时间的最大值。各维度只汇总相同单位的明细。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locout_job_id` | `CHAR(32)` | 无 | 出库作业单主键 |
| `locout_job_no` | `VARCHAR(80)` | `NULL` | 出库作业号 |
| `locout_order_id` | `CHAR(32)` | `NULL` | 出库订单主键 → [`w_locout_order`](#w-locout-order) |
| `locout_order_no` | `VARCHAR(80)` | `NULL` | 出库订单号 |
| `customer_order_no` | `VARCHAR(100)` | `NULL` | 客户订单号 |
| `locout_job_wave_id` | `CHAR(32)` | `NULL` | 出库作业波次主键 → [`w_locout_job_wave`](#w-locout-job-wave) |
| `wave_order` | `INT` | `NULL` | 波次内拣货顺序 |
| `sort_id` | `CHAR(32)` | `NULL` | 分货确认人主键 |
| `sort_time` | `DATETIME(3)` | `NULL` | 分货确认时间 |
| `locout_type` | `VARCHAR(30)` | `NULL` | 出库类型 · [LocoutTypeEnum](./enums.md#locout-type) |
| `locout_status` | `TINYINT` | `NULL` | 出库状态 · [LocoutStatusEnum](./enums.md#locout-status) |
| `sending_time` | `DATETIME(3)` | `NULL` | 预计发货时间 |
| `delivering_time` | `DATETIME(3)` | `NULL` | 要求交货时间 |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `bonded` | `BIT(1)` | `NULL` | 是否保税 |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `carrier_id` | `CHAR(32)` | `NULL` | 承运商主键 → [`b_customer`](./basedata.md#b-customer) |
| `carrier_contact_name` | `VARCHAR(100)` | `NULL` | 承运商联系人姓名 |
| `carrier_contact_phone` | `VARCHAR(50)` | `NULL` | 承运商联系人电话 |
| `express_code` | `VARCHAR(30)` | `NULL` | 快递公司代码 |
| `express_no` | `VARCHAR(100)` | `NULL` | 快递号 |
| `express_sorting_code` | `VARCHAR(100)` | `NULL` | 快递单三段码 |
| `platform_code` | `VARCHAR(50)` | `NULL` | 平台代码 |
| `platform_name` | `VARCHAR(100)` | `NULL` | 平台名称 |
| `platform_order_no` | `VARCHAR(100)` | `NULL` | 平台订单号 |
| `customs_invt_no` | `VARCHAR(100)` | `NULL` | 申报清单号 |
| `consignee_id` | `CHAR(32)` | `NULL` | 收货方主键 → [`b_customer`](./basedata.md#b-customer) |
| `consignee_name` | `VARCHAR(255)` | `NULL` | 收货方名称 |
| `consignee_contact_name` | `VARCHAR(100)` | `NULL` | 收货方联系人姓名 |
| `consignee_contact_phone` | `VARCHAR(50)` | `NULL` | 收货方联系人电话 |
| `postal_code` | `VARCHAR(20)` | `NULL` | 邮政编码 |
| `consignee_region_code` | `CHAR(6)` | `NULL` | 收货区县代码 |
| `consignee_province` | `VARCHAR(100)` | `NULL` | 收货省份 |
| `consignee_city` | `VARCHAR(100)` | `NULL` | 收货城市 |
| `consignee_district` | `VARCHAR(100)` | `NULL` | 收货区县 |
| `consignee_address` | `VARCHAR(500)` | `NULL` | 收货方地址 |
| `consignee_country_code` | `CHAR(3)` | `NULL` | 收货目的国代码 → [`b_country`](./basedata.md#b-country).`country_code` |
| `vehicle_no` | `VARCHAR(50)` | `NULL` | 车牌号 |
| `vehicle_type` | `VARCHAR(30)` | `NULL` | 车辆类型 · [VehicleTypeEnum](./enums.md#vehicle-type) |
| `job_mode` | `VARCHAR(30)` | `NULL` | 作业方式代码 · [JobModeEnum](./enums.md#job-mode) |
| `handling_mode` | `VARCHAR(30)` | `NULL` | 装卸方式代码 · [HandlingModeEnum](./enums.md#handling-mode) |
| `loading_team_id` | `CHAR(32)` | `NULL` | 装卸队主键 → [`b_customer`](./basedata.md#b-customer) |
| `forklift_team_id` | `CHAR(32)` | `NULL` | 叉车组主键 → [`b_customer`](./basedata.md#b-customer) |
| `crane_provider_id` | `CHAR(32)` | `NULL` | 吊机服务商主键 → [`b_customer`](./basedata.md#b-customer) |
| `tally_company_id` | `CHAR(32)` | `NULL` | 理货公司主键 → [`b_customer`](./basedata.md#b-customer) |
| `plan_time` | `DATETIME(3)` | `NULL` | 任务分配时间 |
| `pick_time` | `DATETIME(3)` | `NULL` | 拣货完成时间 |
| `weigh_id` | `CHAR(32)` | `NULL` | 称重人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `weigh_time` | `DATETIME(3)` | `NULL` | 称重时间 |
| `load_time` | `DATETIME(3)` | `NULL` | 装车时间 |
| `pallet_qty` | `DECIMAL(18,6)` | `NULL` | 托盘数量 |
| `express_label_print_count` | `INT` | `NULL` | 快递单打印次数 |
| `packing_list_print_count` | `INT` | `NULL` | 装箱单打印次数 |
| `qc_id` | `CHAR(32)` | `NULL` | 质检人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `qc_time` | `DATETIME(3)` | `NULL` | 质检时间 |
| `audit_id` | `CHAR(32)` | `NULL` | 审核人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `audit_time` | `DATETIME(3)` | `NULL` | 审核时间 |
| `total_piece` | `DECIMAL(18,6)` | `NULL` | 合计件数 |
| `total_qty` | `DECIMAL(18,6)` | `NULL` | 合计数量 |
| `total_volume` | `DECIMAL(18,6)` | `NULL` | 合计体积 |
| `total_net_weight` | `DECIMAL(18,6)` | `NULL` | 合计净重 |
| `total_gross_weight` | `DECIMAL(18,6)` | `NULL` | 合计毛重 |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `locout_ext_json` | `JSON` | `NULL` | 出库扩展JSON |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 永久唯一 | `uk_locout_job_no` | `locout_job_no` |
| 普通 | `idx_w_locout_job_order` | `locout_order_id, deleted, create_time` |
| 普通 | `idx_w_locout_job_wave` | `locout_job_wave_id, deleted` |
| 普通 | `idx_w_locout_job_warehouse` | `warehouse_id, locout_status, deleted, sending_time` |
| 普通 | `idx_w_locout_job_customer` | `entruster_id, locout_status, deleted, create_time` |
| 普通 | `idx_w_locout_job_org` | `sys_org_code, deleted, create_time` |
| 普通 | `idx_w_locout_job_express` | `express_no, deleted` |
| 普通 | `idx_w_locout_job_platform` | `platform_code, platform_order_no, deleted` |
| 普通 | `idx_w_locout_job_declaration` | `customs_invt_no, deleted` |

## 出库作业附件表 · `w_locout_job_attachment` {#w-locout-job-attachment}

一份系统文件与一张出库作业单的关联。

上传后登记文件主键，快照保存原文件名、媒体类型和字节长度。查看及解除关联时按作业权限核验文件归属，仍被引用的文件需保护。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locout_job_attachment_id` | `CHAR(32)` | 无 | 出库作业附件主键 |
| `locout_job_id` | `CHAR(32)` | `NULL` | 出库作业单主键 → [`w_locout_job`](#w-locout-job) |
| `attachment_type` | `VARCHAR(30)` | `NULL` | 附件分类代码 · [LocoutAttachmentEnum](./enums.md#locout-attachment) |
| `sys_file_id` | `CHAR(32)` | `NULL` | 系统文件主键 → [`sys_file.sys_file_id`](../../admin/architecture/data-model.md) |
| `file_name` | `VARCHAR(500)` | `NULL` | 文件名快照 |
| `content_type` | `VARCHAR(128)` | `NULL` | MIME类型 |
| `file_size` | `BIGINT` | `NULL` | 文件大小 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 有效记录唯一 | `uk_locout_job_file_deleted` | `locout_job_id, sys_file_id, deleted` |
| 普通 | `idx_w_locout_job_attachment_file` | `sys_file_id, deleted` |

## 出库作业任务明细表 · `w_locout_job_task_item` {#w-locout-job-task-item}

作业下的一项商品任务。关联订单时指向唯一来源订单行，直接建单时保留独立快照。

勾选任务后逐条足额分配。一条任务可以拆到多个来源，缺货时整条不占用。拣货与装车进度从有效执行明细累计，禁止分配量超过任务量。批次分拆保留同一任务主键。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locout_job_task_item_id` | `CHAR(32)` | 无 | 出库作业任务明细主键 |
| `locout_job_id` | `CHAR(32)` | `NULL` | 出库作业单主键 → [`w_locout_job`](#w-locout-job) |
| `locout_order_item_id` | `CHAR(32)` | `NULL` | 出库订单明细主键 → [`w_locout_order_item`](#w-locout-order-item) |
| `line_no` | `INT` | `NULL` | 行号 |
| `locout_status` | `TINYINT` | `NULL` | 出库状态 · [LocoutStatusEnum](./enums.md#locout-status) |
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
| `pallet_no` | `VARCHAR(50)` | `NULL` | 托盘号 |
| `production_date` | `DATE` | `NULL` | 生产日期 |
| `expiry_date` | `DATE` | `NULL` | 到期日期 |
| `country_code` | `CHAR(3)` | `NULL` | 实际原产国代码 → [`b_country`](./basedata.md#b-country).`country_code` |
| `qc_status` | `VARCHAR(30)` | `NULL` | 质检状态代码 · [QcStatusEnum](./enums.md#qc-status) |
| `task_piece` | `DECIMAL(18,6)` | `NULL` | 任务件数 |
| `task_qty` | `DECIMAL(18,6)` | `NULL` | 任务数量 |
| `task_volume` | `DECIMAL(18,6)` | `NULL` | 任务体积 |
| `task_net_weight` | `DECIMAL(18,6)` | `NULL` | 任务净重 |
| `task_gross_weight` | `DECIMAL(18,6)` | `NULL` | 任务毛重 |
| `plan_piece` | `DECIMAL(18,6)` | `NULL` | 累计计划件数 |
| `plan_qty` | `DECIMAL(18,6)` | `NULL` | 累计计划数量 |
| `plan_volume` | `DECIMAL(18,6)` | `NULL` | 累计计划体积 |
| `plan_net_weight` | `DECIMAL(18,6)` | `NULL` | 累计计划净重 |
| `plan_gross_weight` | `DECIMAL(18,6)` | `NULL` | 累计计划毛重 |
| `plan_id` | `CHAR(32)` | `NULL` | 最近安排计划人主键 |
| `plan_time` | `DATETIME(3)` | `NULL` | 最近安排计划时间 |
| `review_piece` | `DECIMAL(18,6)` | `NULL` | 累计复核件数 |
| `review_qty` | `DECIMAL(18,6)` | `NULL` | 累计复核数量 |
| `review_volume` | `DECIMAL(18,6)` | `NULL` | 累计复核体积 |
| `review_net_weight` | `DECIMAL(18,6)` | `NULL` | 累计复核净重 |
| `review_gross_weight` | `DECIMAL(18,6)` | `NULL` | 累计复核毛重 |
| `pick_piece` | `DECIMAL(18,6)` | `NULL` | 累计拣货件数 |
| `pick_qty` | `DECIMAL(18,6)` | `NULL` | 累计拣货数量 |
| `pick_volume` | `DECIMAL(18,6)` | `NULL` | 累计拣货体积 |
| `pick_net_weight` | `DECIMAL(18,6)` | `NULL` | 累计拣货净重 |
| `pick_gross_weight` | `DECIMAL(18,6)` | `NULL` | 累计拣货毛重 |
| `load_piece` | `DECIMAL(18,6)` | `NULL` | 累计装车件数 |
| `load_qty` | `DECIMAL(18,6)` | `NULL` | 累计装车数量 |
| `load_volume` | `DECIMAL(18,6)` | `NULL` | 累计装车体积 |
| `load_net_weight` | `DECIMAL(18,6)` | `NULL` | 累计装车净重 |
| `load_gross_weight` | `DECIMAL(18,6)` | `NULL` | 累计装车毛重 |
| `pack_id` | `CHAR(32)` | `NULL` | 包装主键 → [`b_pack`](./basedata.md#b-pack) |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `pack_snapshot` | `JSON` | `NULL` | 包装层级及单位换算快照 |
| `price` | `DECIMAL(18,6)` | `NULL` | 单价 |
| `currency_code` | `CHAR(3)` | `NULL` | 币别代码 → [`b_currency`](./basedata.md#b-currency).`currency_code` |
| `total_amount` | `DECIMAL(20,6)` | `NULL` | 总金额 |
| `sku_ext_json` | `JSON` | `NULL` | 商品扩展快照 |
| `item_ext_json` | `JSON` | `NULL` | 明细扩展JSON |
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
| 普通 | `idx_w_locout_job_task_item_status` | `sys_org_code, locout_status, deleted, create_time` |
| 有效记录唯一 | `uk_locout_task_line_deleted` | `locout_job_id, line_no, deleted` |
| 普通 | `idx_w_locout_job_task_item_order_item` | `locout_order_item_id, deleted` |
| 普通 | `idx_w_locout_job_task_item_progress` | `locout_job_id, locout_status, deleted` |
| 普通 | `idx_w_locout_job_task_item_sku` | `sku_id, batch_no, deleted` |
| 普通 | `idx_w_locout_job_task_item_org` | `sys_org_code, deleted, create_time` |

## 出库作业拣货明细表 · `w_locout_job_pick_item` {#w-locout-job-pick-item}

一项任务在一行来源库存上分配的一段数量，确认时对应一处复核区目标。

分配时登记计划、来源占用与策略依据。分批拣货时拆分未执行余量，确认段记录目标库存和占用。只允许取消未执行分配。复核进度按有效复核记录重算。

拣货行的累计装车量按 `locout_job_pick_item_id` 汇总已确认的[装车明细](#w-locout-load-item)，不累计暂存或作废行。复核行、任务行按各自的关联主键汇总并回写。不同单位的任务分别判断余量，所有任务都已装完才能把作业更新为 70。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locout_job_pick_item_id` | `CHAR(32)` | 无 | 出库作业拣货明细主键 |
| `locout_job_id` | `CHAR(32)` | `NULL` | 出库作业单主键 → [`w_locout_job`](#w-locout-job) |
| `locout_job_task_item_id` | `CHAR(32)` | `NULL` | 出库作业任务明细主键 → [`w_locout_job_task_item`](#w-locout-job-task-item) |
| `locout_status` | `TINYINT` | `NULL` | 出库状态 · [LocoutStatusEnum](./enums.md#locout-status) |
| `pick_rule_id` | `CHAR(32)` | `NULL` | 拣货规则主键 → [`b_pick_rule`](./rule.md#b-pick-rule) |
| `rule_snapshot` | `JSON` | `NULL` | 分配策略及命中条件快照 |
| `stock_item_id` | `CHAR(32)` | `NULL` | 来源库存明细主键 → [`w_stock_item`](./stock.md#w-stock-item) |
| `source_stock_used_id` | `CHAR(32)` | `NULL` | 来源占用主键 → [`w_stock_used`](./stock.md#w-stock-used) |
| `ware_bin_id` | `CHAR(32)` | `NULL` | 来源库位主键 → [`b_ware_bin`](./basedata.md#b-ware-bin) |
| `ware_bin_code` | `VARCHAR(50)` | `NULL` | 来源库位编码 |
| `target_stock_item_id` | `CHAR(32)` | `NULL` | 目标库存明细主键 → [`w_stock_item`](./stock.md#w-stock-item) |
| `target_stock_used_id` | `CHAR(32)` | `NULL` | 目标占用主键 → [`w_stock_used`](./stock.md#w-stock-used) |
| `target_ware_bin_id` | `CHAR(32)` | `NULL` | 目标复核库位主键 → [`b_ware_bin`](./basedata.md#b-ware-bin) |
| `target_ware_bin_code` | `VARCHAR(50)` | `NULL` | 目标复核库位代码 |
| `pallet_no` | `VARCHAR(50)` | `NULL` | 托盘号 |
| `target_pallet_no` | `VARCHAR(50)` | `NULL` | 目标托盘号 |
| `stock_event_id` | `CHAR(32)` | `NULL` | 库存变动记录主键 · [库存事件](./stock.md#w-stock-event) |
| `parent_pick_item_id` | `CHAR(32)` | `NULL` | 原拣货明细主键 · [原拣货行](#w-locout-job-pick-item) |
| `exception_reason` | `VARCHAR(500)` | `NULL` | 现场异常原因 |
| `exception_id` | `CHAR(32)` | `NULL` | 反馈异常人主键 |
| `exception_time` | `DATETIME(3)` | `NULL` | 反馈异常时间 |
| `adjust_reason` | `VARCHAR(500)` | `NULL` | 调整库存来源原因 |
| `cancel_id` | `CHAR(32)` | `NULL` | 撤销人主键 |
| `cancel_time` | `DATETIME(3)` | `NULL` | 撤销时间 |
| `plan_area` | `DECIMAL(18,6)` | `NULL` | 计划面积 |
| `pick_area` | `DECIMAL(18,6)` | `NULL` | 实拣面积 |
| `review_area` | `DECIMAL(18,6)` | `NULL` | 累计复核面积 |
| `area_unit` | `CHAR(3)` | `NULL` | 面积单位代码 |
| `plan_piece` | `DECIMAL(18,6)` | `NULL` | 分配件数 |
| `plan_qty` | `DECIMAL(18,6)` | `NULL` | 分配数量 |
| `plan_volume` | `DECIMAL(18,6)` | `NULL` | 分配体积 |
| `plan_net_weight` | `DECIMAL(18,6)` | `NULL` | 分配净重 |
| `plan_gross_weight` | `DECIMAL(18,6)` | `NULL` | 分配毛重 |
| `pick_piece` | `DECIMAL(18,6)` | `NULL` | 实拣件数 |
| `pick_qty` | `DECIMAL(18,6)` | `NULL` | 实拣数量 |
| `pick_volume` | `DECIMAL(18,6)` | `NULL` | 实拣体积 |
| `pick_net_weight` | `DECIMAL(18,6)` | `NULL` | 实拣净重 |
| `pick_gross_weight` | `DECIMAL(18,6)` | `NULL` | 实拣毛重 |
| `review_piece` | `DECIMAL(18,6)` | `NULL` | 累计复核件数 |
| `review_qty` | `DECIMAL(18,6)` | `NULL` | 累计复核数量 |
| `review_volume` | `DECIMAL(18,6)` | `NULL` | 累计复核体积 |
| `review_net_weight` | `DECIMAL(18,6)` | `NULL` | 累计复核净重 |
| `review_gross_weight` | `DECIMAL(18,6)` | `NULL` | 累计复核毛重 |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `pick_id` | `CHAR(32)` | `NULL` | 拣货人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `pick_time` | `DATETIME(3)` | `NULL` | 拣货时间 |
| `item_ext_json` | `JSON` | `NULL` | 明细扩展JSON |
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
| 普通 | `idx_w_locout_job_pick_item_event` | `stock_event_id, deleted` |
| 普通 | `idx_w_locout_job_pick_item_parent` | `parent_pick_item_id, deleted` |
| 普通 | `idx_w_locout_job_pick_item_job` | `locout_job_id, locout_status, deleted` |
| 普通 | `idx_w_locout_job_pick_item_task` | `locout_job_task_item_id, deleted` |
| 普通 | `idx_w_locout_job_pick_item_stock` | `stock_item_id, deleted` |
| 普通 | `idx_w_locout_job_pick_item_org` | `sys_org_code, deleted, create_time` |
| 普通 | `idx_w_locout_job_pick_item_target` | `target_stock_item_id, deleted` |
| 普通 | `idx_w_locout_job_pick_item_source_used` | `source_stock_used_id, deleted` |

## 出库作业复核明细表 · `w_locout_job_review_item` {#w-locout-job-review-item}

一次自动或打包复核对一条已拣明细产生的记录。

从实拣段继承复核区库存和占用。确认时追加，复核本身不改变库存。仅未装车且无有效装车引用的复核记录可整行撤销，装车按累计实装量回写。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locout_job_review_item_id` | `CHAR(32)` | 无 | 出库作业复核明细主键 |
| `locout_job_id` | `CHAR(32)` | `NULL` | 出库作业单主键 → [`w_locout_job`](#w-locout-job) |
| `locout_job_task_item_id` | `CHAR(32)` | `NULL` | 出库作业任务明细主键 → [`w_locout_job_task_item`](#w-locout-job-task-item) |
| `locout_status` | `TINYINT` | `NULL` | 出库状态 · [LocoutStatusEnum](./enums.md#locout-status) |
| `locout_job_pick_item_id` | `CHAR(32)` | `NULL` | 出库作业拣货明细主键 → [`w_locout_job_pick_item`](#w-locout-job-pick-item) |
| `review_mode` | `VARCHAR(16)` | `NULL` | 复核方式 · [ReviewModeEnum](./enums.md#review-mode) |
| `stock_item_id` | `CHAR(32)` | `NULL` | 复核区库存明细主键 → [`w_stock_item`](./stock.md#w-stock-item) |
| `stock_used_id` | `CHAR(32)` | `NULL` | 库存占用主键 → [`w_stock_used`](./stock.md#w-stock-used) |
| `ware_bin_id` | `CHAR(32)` | `NULL` | 复核区库位主键 → [`b_ware_bin`](./basedata.md#b-ware-bin) |
| `ware_bin_code` | `VARCHAR(50)` | `NULL` | 库位代码 |
| `pallet_no` | `VARCHAR(50)` | `NULL` | 托盘号 |
| `barcode` | `VARCHAR(100)` | `NULL` | 实扫商品条码 |
| `event_key` | `VARCHAR(160)` | `NULL` | 业务执行键 |
| `request_hash` | `CHAR(64)` | `NULL` | 业务请求摘要 |
| `cancel_id` | `CHAR(32)` | `NULL` | 撤销人主键 |
| `cancel_time` | `DATETIME(3)` | `NULL` | 撤销时间 |
| `review_area` | `DECIMAL(18,6)` | `NULL` | 复核面积 |
| `load_area` | `DECIMAL(18,6)` | `NULL` | 累计装车面积 |
| `area_unit` | `CHAR(3)` | `NULL` | 面积单位代码 |
| `review_piece` | `DECIMAL(18,6)` | `NULL` | 本次复核件数 |
| `review_qty` | `DECIMAL(18,6)` | `NULL` | 本次复核数量 |
| `review_volume` | `DECIMAL(18,6)` | `NULL` | 本次复核体积 |
| `review_net_weight` | `DECIMAL(18,6)` | `NULL` | 本次复核净重 |
| `review_gross_weight` | `DECIMAL(18,6)` | `NULL` | 本次复核毛重 |
| `load_piece` | `DECIMAL(18,6)` | `NULL` | 累计装车件数 |
| `load_qty` | `DECIMAL(18,6)` | `NULL` | 累计装车数量 |
| `load_volume` | `DECIMAL(18,6)` | `NULL` | 累计装车体积 |
| `load_net_weight` | `DECIMAL(18,6)` | `NULL` | 累计装车净重 |
| `load_gross_weight` | `DECIMAL(18,6)` | `NULL` | 累计装车毛重 |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `review_id` | `CHAR(32)` | `NULL` | 复核人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `review_time` | `DATETIME(3)` | `NULL` | 复核时间 |
| `item_ext_json` | `JSON` | `NULL` | 明细扩展JSON |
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
| 永久唯一 | `uk_locout_review_event_pick` | `event_key, locout_job_pick_item_id` |
| 普通 | `idx_w_locout_job_review_item_job` | `locout_job_id, locout_status, deleted` |
| 普通 | `idx_w_locout_job_review_item_task` | `locout_job_task_item_id, deleted` |
| 普通 | `idx_w_locout_job_review_item_stock` | `stock_item_id, deleted` |
| 普通 | `idx_w_locout_job_review_item_org` | `sys_org_code, deleted, create_time` |
| 普通 | `idx_w_locout_job_review_item_pick` | `locout_job_pick_item_id, deleted` |
| 普通 | `idx_w_locout_job_review_item_used` | `stock_used_id, deleted` |

## 出库装车表 · `w_locout_load` {#w-locout-load}

同仓一次装车，可合并多张作业。仅使用暂存、作废和装车完成三个状态。

直接确认或由草稿确认。车牌必须对应启用车辆，司机及承运信息取当次快照。时间不得晚于当前时间，确认后即出库。不同单位的汇总列留空。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locout_load_id` | `CHAR(32)` | 无 | 出库装车主键 |
| `locout_load_no` | `VARCHAR(80)` | `NULL` | 出库装车单号 |
| `locout_status` | `TINYINT` | `NULL` | 装车单状态，限-100、0、70 · [LocoutStatusEnum](./enums.md#locout-status) |
| `selection_mode` | `VARCHAR(20)` | `NULL` | 装车挑选模式 · [LoadSelectionEnum](./enums.md#load-selection) |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `carrier_id` | `CHAR(32)` | `NULL` | 承运商主键 → [`b_customer`](./basedata.md#b-customer) |
| `carrier_contact_name` | `VARCHAR(100)` | `NULL` | 承运商联系人姓名 |
| `carrier_contact_phone` | `VARCHAR(50)` | `NULL` | 承运商联系人电话 |
| `vehicle_id` | `CHAR(32)` | `NULL` | 车辆主键 → [`b_vehicle`](./basedata.md#b-vehicle) |
| `vehicle_no` | `VARCHAR(50)` | `NULL` | 车牌号 |
| `vehicle_type` | `VARCHAR(30)` | `NULL` | 车辆类型 · [VehicleTypeEnum](./enums.md#vehicle-type) |
| `driver_name` | `VARCHAR(100)` | `NULL` | 司机姓名 |
| `driver_phone` | `VARCHAR(50)` | `NULL` | 司机电话 |
| `confirm_id` | `CHAR(32)` | `NULL` | 装车确认人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `load_time` | `DATETIME(3)` | `NULL` | 实际装车出库时间 |
| `event_key` | `VARCHAR(160)` | `NULL` | 业务执行键 |
| `request_hash` | `CHAR(64)` | `NULL` | 业务请求摘要 |
| `stock_event_id` | `CHAR(32)` | `NULL` | 库存变动记录主键 · [库存事件](./stock.md#w-stock-event) |
| `total_piece` | `DECIMAL(18,6)` | `NULL` | 实装合计件数 |
| `total_qty` | `DECIMAL(18,6)` | `NULL` | 实装合计数量 |
| `total_volume` | `DECIMAL(18,6)` | `NULL` | 实装合计体积 |
| `total_net_weight` | `DECIMAL(18,6)` | `NULL` | 实装合计净重 |
| `total_gross_weight` | `DECIMAL(18,6)` | `NULL` | 实装合计毛重 |
| `pallet_qty` | `DECIMAL(18,6)` | `NULL` | 托盘数量 |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `load_ext_json` | `JSON` | `NULL` | 装车扩展JSON |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 永久唯一 | `uk_locout_load_event` | `event_key` |
| 永久唯一 | `uk_locout_load_no` | `locout_load_no` |
| 普通 | `idx_w_locout_load_warehouse` | `warehouse_id, locout_status, deleted, load_time` |
| 普通 | `idx_w_locout_load_vehicle` | `vehicle_no, deleted, load_time` |
| 普通 | `idx_w_locout_load_carrier` | `carrier_id, deleted, load_time` |
| 普通 | `idx_w_locout_load_org` | `sys_org_code, deleted, create_time` |

- `chk_load_status` 要求 `locout_status IN (-100, 0, 70)`。

## 出库装车明细表 · `w_locout_load_item` {#w-locout-load-item}

一张装车单对一条复核记录的本次实装份额。同一复核记录可分属多张装车单。

暂存只写计划件数。确认按复核剩余量计算本次五项实装值并扣库存及占用。操作以装车单为事务边界，费用按装车明细或合同指定的作业粒度去重。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locout_load_item_id` | `CHAR(32)` | 无 | 出库装车明细主键 |
| `locout_load_id` | `CHAR(32)` | `NULL` | 出库装车主键 → [`w_locout_load`](#w-locout-load) |
| `locout_job_id` | `CHAR(32)` | `NULL` | 出库作业单主键 → [`w_locout_job`](#w-locout-job) |
| `locout_job_task_item_id` | `CHAR(32)` | `NULL` | 出库作业任务明细主键 → [`w_locout_job_task_item`](#w-locout-job-task-item) |
| `locout_job_pick_item_id` | `CHAR(32)` | `NULL` | 出库作业拣货明细主键 → [`w_locout_job_pick_item`](#w-locout-job-pick-item) |
| `locout_job_review_item_id` | `CHAR(32)` | `NULL` | 出库作业复核明细主键 → [`w_locout_job_review_item`](#w-locout-job-review-item) |
| `locout_status` | `TINYINT` | `NULL` | 明细状态，限-100、0、70 · [LocoutStatusEnum](./enums.md#locout-status) |
| `stock_item_id` | `CHAR(32)` | `NULL` | 复核区库存明细主键 → [`w_stock_item`](./stock.md#w-stock-item) |
| `stock_used_id` | `CHAR(32)` | `NULL` | 库存占用主键 → [`w_stock_used`](./stock.md#w-stock-used) |
| `ware_bin_id` | `CHAR(32)` | `NULL` | 库位主键 → [`b_ware_bin`](./basedata.md#b-ware-bin) |
| `ware_bin_code` | `VARCHAR(50)` | `NULL` | 库位代码 |
| `pallet_no` | `VARCHAR(50)` | `NULL` | 托盘号 |
| `planned_piece` | `DECIMAL(18,6)` | `NULL` | 草稿计划装车件数 |
| `planned_qty` | `DECIMAL(18,6)` | `NULL` | 草稿计划装车主数量 |
| `load_area` | `DECIMAL(18,6)` | `NULL` | 实装面积 |
| `area_unit` | `CHAR(3)` | `NULL` | 面积单位代码 |
| `load_piece` | `DECIMAL(18,6)` | `NULL` | 本次实装件数 |
| `load_qty` | `DECIMAL(18,6)` | `NULL` | 本次实装数量 |
| `load_volume` | `DECIMAL(18,6)` | `NULL` | 本次实装体积 |
| `load_net_weight` | `DECIMAL(18,6)` | `NULL` | 本次实装净重 |
| `load_gross_weight` | `DECIMAL(18,6)` | `NULL` | 本次实装毛重 |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `item_ext_json` | `JSON` | `NULL` | 明细扩展JSON |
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
| 有效记录唯一 | `uk_load_review_deleted` | `locout_load_id, locout_job_review_item_id, deleted` |
| 普通 | `idx_w_locout_load_item_review` | `locout_job_review_item_id, deleted, locout_status` |
| 普通 | `idx_w_locout_load_item_job` | `locout_job_id, locout_status, deleted` |
| 普通 | `idx_w_locout_load_item_stock` | `stock_item_id, deleted` |
| 普通 | `idx_w_locout_load_item_org` | `sys_org_code, deleted, create_time` |

- `chk_load_item_status` 要求 `locout_status IN (-100, 0, 70)`。
