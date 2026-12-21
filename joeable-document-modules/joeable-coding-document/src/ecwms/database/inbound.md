---
pageClass: ecwms-dictionary
---

# 入库管理字段字典

订单表达委托量，作业任务承接计划量，登记明细确认实收，计划建议库位，上架明细记录执行结果。直接建作业可以没有订单，关联订单时必须验证订单行确实属于该订单。各级按自己承接的总量判定部分或完成，禁止用下级的最大状态代替汇总。

[入库状态](./enums.md#locin-status) 中，订单在审核后按任务量推进至 15 或 20。任务及作业按实收和实上架推进至 35、40、55、60。退货使用原出库订单追溯，实际收货进入独立来源。

[表结构约定](./conventions.md) · [查看关系图](./relationship.md#inbound) · [全部业务表](./index.md)

## 入库订单表 · `w_locin_order` {#w-locin-order}

一个仓库向一个委托人承接的一张入库订单，可以分成多次作业。

审核后允许分配未下达量。客户单号只作追溯，内部订单号永久唯一。收货退回时关联原出库订单。预计到货及运输资料可作为作业初值。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locin_order_id` | `CHAR(32)` | 无 | 入库订单主键 |
| `locin_order_no` | `VARCHAR(80)` | `NULL` | 入库订单号 |
| `customer_order_no` | `VARCHAR(100)` | `NULL` | 客户订单号 |
| `locin_type` | `VARCHAR(30)` | `NULL` | 入库类型 · [LocinTypeEnum](./enums.md#locin-type) |
| `locin_status` | `TINYINT` | `NULL` | 入库状态 · [LocinStatusEnum](./enums.md#locin-status) |
| `arriving_time` | `DATETIME(3)` | `NULL` | 预计到达时间 |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `bonded` | `BIT(1)` | `NULL` | 是否保税 |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `supplier_id` | `CHAR(32)` | `NULL` | 供应商主键 → [`b_customer`](./basedata.md#b-customer) |
| `supplier_contact_name` | `VARCHAR(100)` | `NULL` | 供应商联系人姓名 |
| `supplier_contact_phone` | `VARCHAR(50)` | `NULL` | 供应商联系人电话 |
| `bill_no` | `VARCHAR(100)` | `NULL` | 提单号 |
| `container_no` | `VARCHAR(100)` | `NULL` | 集装箱号 |
| `seal_no` | `VARCHAR(100)` | `NULL` | 集装箱封志/封铅号 |
| `voyage_no` | `VARCHAR(50)` | `NULL` | 航班航次号 |
| `pallet_qty` | `DECIMAL(18,6)` | `NULL` | 托盘数量 |
| `vehicle_no` | `VARCHAR(50)` | `NULL` | 车牌号 |
| `vehicle_type` | `VARCHAR(30)` | `NULL` | 车辆类型 · [VehicleTypeEnum](./enums.md#vehicle-type) |
| `return_locout_order_id` | `CHAR(32)` | `NULL` | 退货关联的原出库订单 → [`w_locout_order`](./outbound.md#w-locout-order) |
| `return_reason` | `VARCHAR(255)` | `NULL` | 退货原因 |
| `audit_id` | `CHAR(32)` | `NULL` | 审核人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `audit_time` | `DATETIME(3)` | `NULL` | 审核时间 |
| `locin_ext_json` | `JSON` | `NULL` | 入库扩展JSON |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 永久唯一 | `uk_locin_order_no` | `locin_order_no` |
| 普通 | `idx_w_locin_order_ref` | `entruster_id, customer_order_no, deleted` |
| 普通 | `idx_w_locin_order_warehouse` | `warehouse_id, locin_status, deleted, arriving_time` |
| 普通 | `idx_w_locin_order_customer` | `entruster_id, locin_status, deleted, create_time` |
| 普通 | `idx_w_locin_order_org` | `sys_org_code, deleted, create_time` |
| 普通 | `idx_w_locin_order_supplier` | `supplier_id, deleted` |

## 入库订单明细表 · `w_locin_order_item` {#w-locin-order-item}

一张订单的一个行号，明确货主、商品、包装及委托数量。相同商品可按批次分行。

订货时保存商品、包装、价格及扩展快照。订单预计属性与实际收货批次分别保存。下达、撤销作业时按行校验剩余量并更新累计任务量。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locin_order_item_id` | `CHAR(32)` | 无 | 入库订单明细主键 |
| `locin_order_id` | `CHAR(32)` | `NULL` | 入库订单主键 → [`w_locin_order`](#w-locin-order) |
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
| 有效记录唯一 | `uk_locin_order_line_deleted` | `locin_order_id, line_no, deleted` |
| 普通 | `idx_w_locin_order_item_sku` | `sku_id, batch_no, deleted` |
| 普通 | `idx_w_locin_order_item_owner` | `entruster_id, shipper_id, deleted` |
| 普通 | `idx_w_locin_order_item_org` | `sys_org_code, deleted, create_time` |

## 入库作业单表 · `w_locin_job` {#w-locin-job}

一次入库作业，可以直接建单或关联一张订单。同一来源订单允许分批执行。

保存后锁定来源方式。审核时核对仓库、委托人和剩余订单量。收货时直接登记品质，实际上架单独记录时间。各维度只汇总相同单位的明细。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locin_job_id` | `CHAR(32)` | 无 | 入库作业单主键 |
| `locin_job_no` | `VARCHAR(80)` | `NULL` | 入库作业号 |
| `locin_order_id` | `CHAR(32)` | `NULL` | 入库订单主键 → [`w_locin_order`](#w-locin-order) |
| `locin_order_no` | `VARCHAR(80)` | `NULL` | 入库订单号 |
| `customer_order_no` | `VARCHAR(100)` | `NULL` | 客户订单号 |
| `locin_type` | `VARCHAR(30)` | `NULL` | 入库类型 · [LocinTypeEnum](./enums.md#locin-type) |
| `locin_status` | `TINYINT` | `NULL` | 入库状态 · [LocinStatusEnum](./enums.md#locin-status) |
| `arriving_time` | `DATETIME(3)` | `NULL` | 预计到达时间 |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](./basedata.md#b-warehouse) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `bonded` | `BIT(1)` | `NULL` | 是否保税 |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `supplier_id` | `CHAR(32)` | `NULL` | 供应商主键 → [`b_customer`](./basedata.md#b-customer) |
| `supplier_contact_name` | `VARCHAR(100)` | `NULL` | 供应商联系人姓名 |
| `supplier_contact_phone` | `VARCHAR(50)` | `NULL` | 供应商联系人电话 |
| `bill_no` | `VARCHAR(100)` | `NULL` | 提单号 |
| `container_no` | `VARCHAR(100)` | `NULL` | 集装箱号 |
| `seal_no` | `VARCHAR(100)` | `NULL` | 集装箱封志/封铅号 |
| `voyage_no` | `VARCHAR(50)` | `NULL` | 航班航次号 |
| `pallet_qty` | `DECIMAL(18,6)` | `NULL` | 托盘数量 |
| `vehicle_no` | `VARCHAR(50)` | `NULL` | 车牌号 |
| `vehicle_type` | `VARCHAR(30)` | `NULL` | 车辆类型 · [VehicleTypeEnum](./enums.md#vehicle-type) |
| `carrier_id` | `CHAR(32)` | `NULL` | 承运商主键 → [`b_customer`](./basedata.md#b-customer) |
| `carrier_contact_name` | `VARCHAR(100)` | `NULL` | 承运商联系人姓名 |
| `carrier_contact_phone` | `VARCHAR(50)` | `NULL` | 承运商联系人电话 |
| `job_mode` | `VARCHAR(30)` | `NULL` | 作业方式代码 · [JobModeEnum](./enums.md#job-mode) |
| `handling_mode` | `VARCHAR(30)` | `NULL` | 装卸方式代码 · [HandlingModeEnum](./enums.md#handling-mode) |
| `loading_team_id` | `CHAR(32)` | `NULL` | 装卸队主键 → [`b_customer`](./basedata.md#b-customer) |
| `forklift_team_id` | `CHAR(32)` | `NULL` | 叉车组主键 → [`b_customer`](./basedata.md#b-customer) |
| `crane_provider_id` | `CHAR(32)` | `NULL` | 吊机服务商主键 → [`b_customer`](./basedata.md#b-customer) |
| `tally_company_id` | `CHAR(32)` | `NULL` | 理货公司主键 → [`b_customer`](./basedata.md#b-customer) |
| `arrived_time` | `DATETIME(3)` | `NULL` | 实际到货时间 |
| `put_time` | `DATETIME(3)` | `NULL` | 上架完成时间 |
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
| `locin_ext_json` | `JSON` | `NULL` | 入库扩展JSON |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 永久唯一 | `uk_locin_job_no` | `locin_job_no` |
| 普通 | `idx_w_locin_job_order` | `locin_order_id, deleted, create_time` |
| 普通 | `idx_w_locin_job_warehouse` | `warehouse_id, locin_status, deleted, arriving_time` |
| 普通 | `idx_w_locin_job_customer` | `entruster_id, locin_status, deleted, create_time` |
| 普通 | `idx_w_locin_job_org` | `sys_org_code, deleted, create_time` |
| 普通 | `idx_w_locin_job_supplier` | `supplier_id, deleted` |

## 入库作业附件表 · `w_locin_job_attachment` {#w-locin-job-attachment}

一份系统文件与一张入库作业单的关联。

上传后登记文件主键，快照保存原文件名、媒体类型和字节长度。查看及解除关联时按作业权限核验文件归属，仍被引用的文件需保护。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locin_job_attachment_id` | `CHAR(32)` | 无 | 入库作业附件主键 |
| `locin_job_id` | `CHAR(32)` | `NULL` | 入库作业单主键 → [`w_locin_job`](#w-locin-job) |
| `attachment_type` | `VARCHAR(30)` | `NULL` | 附件分类代码 · [LocinAttachmentEnum](./enums.md#locin-attachment) |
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
| 有效记录唯一 | `uk_locin_job_file_deleted` | `locin_job_id, sys_file_id, deleted` |
| 普通 | `idx_w_locin_job_attachment_file` | `sys_file_id, deleted` |

## 入库作业任务明细表 · `w_locin_job_task_item` {#w-locin-job-task-item}

作业下的一项商品任务。关联订单时指向唯一来源订单行，直接建单时保留独立快照。

任务审核后允许分批收货。收货量和上架量随实际登记、撤销同步更新，计划库位仅供建议。批次分拆保留同一任务主键。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locin_job_task_item_id` | `CHAR(32)` | 无 | 入库作业任务明细主键 |
| `locin_job_id` | `CHAR(32)` | `NULL` | 入库作业单主键 → [`w_locin_job`](#w-locin-job) |
| `locin_order_item_id` | `CHAR(32)` | `NULL` | 入库订单明细主键 → [`w_locin_order_item`](#w-locin-order-item) |
| `line_no` | `INT` | `NULL` | 行号 |
| `locin_status` | `TINYINT` | `NULL` | 入库状态 · [LocinStatusEnum](./enums.md#locin-status) |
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
| `act_piece` | `DECIMAL(18,6)` | `NULL` | 累计登记件数 |
| `act_qty` | `DECIMAL(18,6)` | `NULL` | 累计登记数量 |
| `act_volume` | `DECIMAL(18,6)` | `NULL` | 累计登记体积 |
| `act_net_weight` | `DECIMAL(18,6)` | `NULL` | 累计登记净重 |
| `act_gross_weight` | `DECIMAL(18,6)` | `NULL` | 累计登记毛重 |
| `put_piece` | `DECIMAL(18,6)` | `NULL` | 累计上架件数 |
| `put_qty` | `DECIMAL(18,6)` | `NULL` | 累计上架数量 |
| `put_volume` | `DECIMAL(18,6)` | `NULL` | 累计上架体积 |
| `put_net_weight` | `DECIMAL(18,6)` | `NULL` | 累计上架净重 |
| `put_gross_weight` | `DECIMAL(18,6)` | `NULL` | 累计上架毛重 |
| `plan_ware_bin_id` | `CHAR(32)` | `NULL` | 计划库位主键 → [`b_ware_bin`](./basedata.md#b-ware-bin) |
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
| `forced` | `BIT(1)` | `NULL` | 是否强制完成收货 |
| `force_id` | `CHAR(32)` | `NULL` | 强制完成人主键 |
| `force_time` | `DATETIME(3)` | `NULL` | 强制完成时间 |
| `short_qty` | `DECIMAL(18,6)` | `NULL` | 强制结清的短收数量 |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 有效记录唯一 | `uk_locin_task_line_deleted` | `locin_job_id, line_no, deleted` |
| 普通 | `idx_w_locin_job_task_item_order_item` | `locin_order_item_id, deleted` |
| 普通 | `idx_w_locin_job_task_item_progress` | `locin_job_id, locin_status, deleted` |
| 普通 | `idx_w_locin_job_task_item_sku` | `sku_id, batch_no, deleted` |
| 普通 | `idx_w_locin_job_task_item_org` | `sys_org_code, deleted, create_time` |

## 入库作业登记明细表 · `w_locin_job_act_item` {#w-locin-job-act-item}

一次确认收货中同一任务、实际批次、托盘与货主的一笔收货。

按收货时间生成库存来源和待上架余额。同次确认中任务、货主、批次、实物托盘和收货属性相同的商品合为一笔登记。复核实物属性、包装、单价和监管信息后由收货记录冻结快照，收货时间决定原始库龄。

确认时按品质分别建立库存余额和流水。单一品质写入登记行，混合品质时登记行的 `qc_status` 为空，按同一来源下的余额和流水查两种品质。`qc_id` 和 `qc_time` 记录收货时的判定人和时间。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locin_job_act_item_id` | `CHAR(32)` | 无 | 入库作业登记明细主键 |
| `locin_job_id` | `CHAR(32)` | `NULL` | 入库作业单主键 → [`w_locin_job`](#w-locin-job) |
| `locin_job_task_item_id` | `CHAR(32)` | `NULL` | 入库作业任务明细主键 → [`w_locin_job_task_item`](#w-locin-job-task-item) |
| `locin_status` | `TINYINT` | `NULL` | 入库状态 · [LocinStatusEnum](./enums.md#locin-status) |
| `sku_id` | `CHAR(32)` | `NULL` | 商品主键 → [`b_sku`](./basedata.md#b-sku) |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](./basedata.md#b-customer) |
| `shipper_id` | `CHAR(32)` | `NULL` | 货主主键 → [`b_customer`](./basedata.md#b-customer) |
| `supplier_id` | `CHAR(32)` | `NULL` | 供应商主键 → [`b_customer`](./basedata.md#b-customer) |
| `batch_no` | `VARCHAR(50)` | `NULL` | 批次号 |
| `pallet_no` | `VARCHAR(50)` | `NULL` | 托盘号 |
| `production_date` | `DATE` | `NULL` | 生产日期 |
| `expiry_date` | `DATE` | `NULL` | 到期日期 |
| `country_code` | `CHAR(3)` | `NULL` | 实际原产国代码 → [`b_country`](./basedata.md#b-country).`country_code` |
| `qc_status` | `VARCHAR(30)` | `NULL` | 质检状态代码 · [QcStatusEnum](./enums.md#qc-status) |
| `pallet_total_weight` | `DECIMAL(18,6)` | `NULL` | 整托总重量 |
| `act_piece` | `DECIMAL(18,6)` | `NULL` | 登记件数 |
| `act_qty` | `DECIMAL(18,6)` | `NULL` | 登记数量 |
| `act_volume` | `DECIMAL(18,6)` | `NULL` | 登记体积 |
| `act_net_weight` | `DECIMAL(18,6)` | `NULL` | 登记净重 |
| `act_gross_weight` | `DECIMAL(18,6)` | `NULL` | 登记毛重 |
| `plan_piece` | `DECIMAL(18,6)` | `NULL` | 累计计划件数 |
| `plan_qty` | `DECIMAL(18,6)` | `NULL` | 累计计划数量 |
| `plan_volume` | `DECIMAL(18,6)` | `NULL` | 累计计划体积 |
| `plan_net_weight` | `DECIMAL(18,6)` | `NULL` | 累计计划净重 |
| `plan_gross_weight` | `DECIMAL(18,6)` | `NULL` | 累计计划毛重 |
| `put_piece` | `DECIMAL(18,6)` | `NULL` | 累计上架件数 |
| `put_qty` | `DECIMAL(18,6)` | `NULL` | 累计上架数量 |
| `put_volume` | `DECIMAL(18,6)` | `NULL` | 累计上架体积 |
| `put_net_weight` | `DECIMAL(18,6)` | `NULL` | 累计上架净重 |
| `put_gross_weight` | `DECIMAL(18,6)` | `NULL` | 累计上架毛重 |
| `pack_id` | `CHAR(32)` | `NULL` | 包装主键 → [`b_pack`](./basedata.md#b-pack) |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `pack_snapshot` | `JSON` | `NULL` | 包装层级及单位换算快照 |
| `price` | `DECIMAL(18,6)` | `NULL` | 单价 |
| `currency_code` | `CHAR(3)` | `NULL` | 币别代码 → [`b_currency`](./basedata.md#b-currency).`currency_code` |
| `total_amount` | `DECIMAL(20,6)` | `NULL` | 总金额 |
| `ware_bin_id` | `CHAR(32)` | `NULL` | 实际收货库位主键 → [`b_ware_bin`](./basedata.md#b-ware-bin) |
| `ware_bin_code` | `VARCHAR(50)` | `NULL` | 收货库位编码快照 |
| `receiver_id` | `CHAR(32)` | `NULL` | 收货人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `receive_time` | `DATETIME(3)` | `NULL` | 收货时间 |
| `qc_id` | `CHAR(32)` | `NULL` | 质检人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `qc_time` | `DATETIME(3)` | `NULL` | 质检时间 |
| `item_ext_json` | `JSON` | `NULL` | 明细扩展JSON |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `act_area` | `DECIMAL(18,6)` | `NULL` | 实际收货面积 |
| `plan_area` | `DECIMAL(18,6)` | `NULL` | 累计计划面积 |
| `put_area` | `DECIMAL(18,6)` | `NULL` | 累计上架面积 |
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
| 普通 | `idx_w_locin_job_act_item_task` | `locin_job_task_item_id, deleted, receive_time` |
| 普通 | `idx_w_locin_job_act_item_job` | `locin_job_id, locin_status, deleted` |
| 普通 | `idx_w_locin_job_act_item_sku` | `sku_id, batch_no, deleted` |
| 普通 | `idx_w_locin_job_act_item_bin` | `ware_bin_id, deleted` |
| 普通 | `idx_w_locin_job_act_item_org` | `sys_org_code, deleted, create_time` |

## 入库上架计划明细表 · `w_locin_job_plan_item` {#w-locin-job-plan-item}

一条收货登记拟上架到一个目标库位的计划。

按待上架余量拆分，记录命中规则、推荐库位和计划值。计划只占用预计容量，实际执行时更新累计上架值。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locin_job_plan_item_id` | `CHAR(32)` | 无 | 入库上架计划明细主键 |
| `locin_job_id` | `CHAR(32)` | `NULL` | 入库作业单主键 → [`w_locin_job`](#w-locin-job) |
| `locin_job_act_item_id` | `CHAR(32)` | `NULL` | 入库作业登记明细主键 → [`w_locin_job_act_item`](#w-locin-job-act-item) |
| `locin_status` | `TINYINT` | `NULL` | 入库状态 · [LocinStatusEnum](./enums.md#locin-status) |
| `put_rule_id` | `CHAR(32)` | `NULL` | 上架规则主键 → [`b_put_rule`](./rule.md#b-put-rule) |
| `rule_snapshot` | `JSON` | `NULL` | 上架规则及命中条件快照 |
| `ware_bin_id` | `CHAR(32)` | `NULL` | 推荐库位主键 → [`b_ware_bin`](./basedata.md#b-ware-bin) |
| `plan_ware_bin_code` | `VARCHAR(50)` | `NULL` | 计划库位代码 |
| `plan_piece` | `DECIMAL(18,6)` | `NULL` | 计划件数 |
| `plan_qty` | `DECIMAL(18,6)` | `NULL` | 计划数量 |
| `plan_volume` | `DECIMAL(18,6)` | `NULL` | 计划体积 |
| `plan_net_weight` | `DECIMAL(18,6)` | `NULL` | 计划净重 |
| `plan_gross_weight` | `DECIMAL(18,6)` | `NULL` | 计划毛重 |
| `put_piece` | `DECIMAL(18,6)` | `NULL` | 累计上架件数 |
| `put_qty` | `DECIMAL(18,6)` | `NULL` | 累计上架数量 |
| `put_volume` | `DECIMAL(18,6)` | `NULL` | 累计上架体积 |
| `put_net_weight` | `DECIMAL(18,6)` | `NULL` | 累计上架净重 |
| `put_gross_weight` | `DECIMAL(18,6)` | `NULL` | 累计上架毛重 |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `source_stock_item_id` | `CHAR(32)` | `NULL` | 待上架的来源库存行 → [`w_stock_item`](./stock.md#w-stock-item) |
| `plan_area` | `DECIMAL(18,6)` | `NULL` | 计划面积 |
| `put_area` | `DECIMAL(18,6)` | `NULL` | 累计上架面积 |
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
| 普通 | `idx_w_locin_plan_stock` | `source_stock_item_id, deleted` |
| 普通 | `idx_w_locin_job_plan_item_receipt` | `locin_job_act_item_id, deleted` |
| 普通 | `idx_w_locin_job_plan_item_job` | `locin_job_id, locin_status, deleted` |
| 普通 | `idx_w_locin_job_plan_item_bin` | `ware_bin_id, locin_status, deleted` |
| 普通 | `idx_w_locin_job_plan_item_org` | `sys_org_code, deleted, create_time` |

## 入库上架明细表 · `w_locin_job_put_item` {#w-locin-job-put-item}

一次从待上架库存到实际目标库位的转移。

执行时核对收货来源与可上架量。记录实际库位和托盘，偏离推荐位置时提示操作员，系统仍校验实际库位、监管、品质和容量。来源、目标余额和两笔流水同时生效，原始收货时间保持不变。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `locin_job_put_item_id` | `CHAR(32)` | 无 | 入库上架明细主键 |
| `locin_job_id` | `CHAR(32)` | `NULL` | 入库作业单主键 → [`w_locin_job`](#w-locin-job) |
| `locin_job_act_item_id` | `CHAR(32)` | `NULL` | 入库作业登记明细主键 → [`w_locin_job_act_item`](#w-locin-job-act-item) |
| `locin_job_plan_item_id` | `CHAR(32)` | `NULL` | 入库上架计划明细主键 → [`w_locin_job_plan_item`](#w-locin-job-plan-item) |
| `locin_status` | `TINYINT` | `NULL` | 入库状态 · [LocinStatusEnum](./enums.md#locin-status) |
| `stock_origin_id` | `CHAR(32)` | `NULL` | 库存来源主键 → [`w_stock_origin`](./stock.md#w-stock-origin) |
| `source_stock_item_id` | `CHAR(32)` | `NULL` | 来源库存明细主键 → [`w_stock_item`](./stock.md#w-stock-item) |
| `target_stock_item_id` | `CHAR(32)` | `NULL` | 目标库存明细主键 → [`w_stock_item`](./stock.md#w-stock-item) |
| `ware_bin_id` | `CHAR(32)` | `NULL` | 实际目标库位主键 → [`b_ware_bin`](./basedata.md#b-ware-bin) |
| `ware_bin_code` | `VARCHAR(50)` | `NULL` | 上架时库位编码 |
| `pallet_no` | `VARCHAR(50)` | `NULL` | 托盘号 |
| `put_piece` | `DECIMAL(18,6)` | `NULL` | 上架件数 |
| `put_qty` | `DECIMAL(18,6)` | `NULL` | 上架数量 |
| `put_volume` | `DECIMAL(18,6)` | `NULL` | 上架体积 |
| `put_net_weight` | `DECIMAL(18,6)` | `NULL` | 上架净重 |
| `put_gross_weight` | `DECIMAL(18,6)` | `NULL` | 上架毛重 |
| `piece_unit` | `CHAR(3)` | `NULL` | 件数单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](./basedata.md#b-unit).`unit_code` |
| `put_id` | `CHAR(32)` | `NULL` | 上架人主键 → [`sys_user.sys_user_id`](../../admin/architecture/data-model.md) |
| `put_time` | `DATETIME(3)` | `NULL` | 上架时间 |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `put_area` | `DECIMAL(18,6)` | `NULL` | 实际上架面积 |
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
| 普通 | `idx_w_locin_job_put_item_plan` | `locin_job_plan_item_id, deleted` |
| 普通 | `idx_w_locin_job_put_item_receipt` | `locin_job_act_item_id, deleted` |
| 普通 | `idx_w_locin_job_put_item_job` | `locin_job_id, deleted, put_time` |
| 普通 | `idx_w_locin_job_put_item_origin` | `stock_origin_id, deleted` |
| 普通 | `idx_w_locin_job_put_item_bin` | `ware_bin_id, put_time, deleted` |
| 普通 | `idx_w_locin_job_put_item_org` | `sys_org_code, deleted, create_time` |
