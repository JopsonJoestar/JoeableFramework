---
pageClass: ecwms-enums
---

# 业务枚举及编码

本页定义 ECWMS 的 51 个业务枚举和 317 个枚举项。实现位于 `joeable-logical-ecwms` 的 `com.joeableframework.ecwms.common.enums` 包。点击关联字段可查看设计中的业务表。

## 使用约定

- 枚举类按业务名称加 `Enum` 命名。整本字典采用大写英文，单词间用下划线分隔，例如 `LocoutStatusEnum` 对应 `LOCOUT_STATUS`。
- 枚举项使用单个大写英文单词或单个大写英文字母。字符串编码与枚举项同名，性别采用表中列出的单字符数字编码。
- 作业进度和费用收支方向使用有符号 `TINYINT`，按“编码”列存值。进行时表示部分完成，完成状态使用过去分词。例如 `LOADING` 表示部分装车，`LOADED` 表示装车完成。
- 每个枚举实现 [`IBaseEnum<T>` 与 @SysDict](../../framework/backend/core/json.md#业务枚举)，通过 `@EnumValue` 和 `@JsonValue` 保存及输出编码。`fromCode(Object)` 按类型和值精确查找，拒绝前后空白、大小写不符及未知值，不按序号转换。

## 编码类型

`LocinStatusEnum`、`LocoutOrderStatusEnum`、`WaveStatusEnum`、`LocoutStatusEnum`、`LocnerMoveStatusEnum`、`LocnerCountStatusEnum`、`LocnerFrozenStatusEnum` 和 `CostDirectionEnum` 使用 `Integer`。其余 37 个枚举使用 `String`，包括性别。

字典管理明细统一保存文本键，例如 `"70"`。选项接口和业务 JSON 使用枚举的编码类型。出库作废、暂存、部分装车和装车完成分别是数字 `-100`、`0`、`65`、`70`，收入和支出分别是数字 `1`、`-1`。性别男和重量单位类型分别是字符串 `"1"`、`"W"`。

[内置字典](../../admin/basedata/sys-dict.md#枚举同步)在启动扫描后即可查询。同步只补齐缺少的字典和明细，管理员可调整显示名称、颜色和排序。装车完成在 Java 中用 `LocoutStatusEnum.LOADED` 判断，前端用 `record.locoutStatus === 70`。

## 基础资料与作业规则

### `RuleCodeEnum` · 作业规则项目 {#rule-code}

字典编码 `RULE_CODE`

关联字段 [`b_put_rule_item.rule_code`](./rule.md#b-put-rule-item)、[`b_pick_rule_item.rule_code`](./rule.md#b-pick-rule-item)、[`b_wave_rule_item.rule_code`](./rule.md#b-wave-rule-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `ZONE` | `ZONE` | 指定库区 |
| `FUNCTION` | `FUNCTION` | 库区类型 |
| `MODE` | `MODE` | 库区属性 |
| `BIN` | `BIN` | 库位类型 |
| `EMPTY` | `EMPTY` | 仅允许空库位 |
| `MIXING` | `MIXING` | 禁止混放 |
| `PRODUCT` | `PRODUCT` | 优先同商品 |
| `BATCH` | `BATCH` | 优先同批次 |
| `PACK` | `PACK` | 优先同包装 |
| `PRODUCTION` | `PRODUCTION` | 生产日期 |
| `VACANT` | `VACANT` | 优先空库位 |
| `CAPACITY` | `CAPACITY` | 剩余容量 |
| `SEQUENCE` | `SEQUENCE` | 库位次序 |
| `RECEIPT` | `RECEIPT` | 收货时间 |
| `EXPIRY` | `EXPIRY` | 先到期先出 |
| `PALLET` | `PALLET` | 优先整托 |
| `CARTON` | `CARTON` | 优先整箱 |
| `LOOSE` | `LOOSE` | 优先拆零 |
| `EXACT` | `EXACT` | 精确匹配 |
| `CONCENTRATE` | `CONCENTRATE` | 减少跨库位拆分 |
| `WINDOW` | `WINDOW` | 订单时间窗口 |
| `PLATFORM` | `PLATFORM` | 业务平台 |
| `TYPE` | `TYPE` | 出库类型 |
| `EXPRESS` | `EXPRESS` | 快递公司 |
| `CONSIGNEE` | `CONSIGNEE` | 收货方 |
| `VEHICLE` | `VEHICLE` | 车辆 |
| `CREATED` | `CREATED` | 订单创建时间 |
| `SENDING` | `SENDING` | 预计发货时间 |
| `DELIVERY` | `DELIVERY` | 要求交货时间 |

同一项目在不同作业下可以有不同参数。创建或编辑步骤时，以[对应目录](../development/index.md#operation-rules)为准。

### `UnitTypeEnum` · 计量单位类型 {#unit-type}

字典编码 `UNIT_TYPE`

关联字段 [`b_unit.unit_type`](./basedata.md#b-unit)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `Q` | `Q` | 数量 |
| `W` | `W` | 重量 |
| `A` | `A` | 面积 |
| `V` | `V` | 体积 |
| `L` | `L` | 长度 |
| `O` | `O` | 其他 |

重量、面积、体积和长度按同类基准换算。件、箱和托盘属于数量类，商品包装决定每箱或每托对应的主单位数量。

### `GenderEnum` · 性别 {#gender}

字典编码 `GENDER`

关联字段 [`b_customer_contact.gender`](./basedata.md#b-customer-contact)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `UNKNOWN` | `0` | 未知 |
| `MALE` | `1` | 男 |
| `FEMALE` | `2` | 女 |

`gender` 使用 `CHAR(1)`，保存字符 `0`、`1`、`2`。

### `DataTypeEnum` · 数据类型 {#data-type}

字典编码 `DATA_TYPE`

关联字段 [`b_ext_field_config.data_type`](./basedata.md#b-ext-field-config)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `STRING` | `STRING` | 文本 |
| `INTEGER` | `INTEGER` | 整数 |
| `DECIMAL` | `DECIMAL` | 小数 |
| `BOOLEAN` | `BOOLEAN` | 布尔 |
| `DATE` | `DATE` | 日期 |
| `DATETIME` | `DATETIME` | 日期时间 |
| `STRINGS` | `STRINGS` | 文本数组 |
| `DECIMALS` | `DECIMALS` | 小数数组 |

扩展字段配置仅允许 `STRING`、`INTEGER`、`DECIMAL`、`BOOLEAN`、`DATE`、`DATETIME` 六种标量。`STRINGS` 和 `DECIMALS` 表示数组，不能用于该配置。

### `CustomerTypeEnum` · 客户类型 {#customer-type}

字典编码 `CUSTOMER_TYPE`

关联字段 [`b_customer_role.customer_type`](./basedata.md#b-customer-role)、[`b_customer_relation.customer_type`](./basedata.md#b-customer-relation)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `ENTRUSTER` | `ENTRUSTER` | 委托人 |
| `SHIPPER` | `SHIPPER` | 货主 |
| `SUPPLIER` | `SUPPLIER` | 供应商 |
| `CARRIER` | `CARRIER` | 承运商 |
| `PROVIDER` | `PROVIDER` | 服务商 |

同一客户可登记多个角色。装卸队、叉车组、吊机和理货单位按服务商登记。

### `WareZoneModeEnum` · 库区属性 {#ware-zone-mode}

字典编码 `WARE_ZONE_MODE`

关联字段 [`b_ware_zone.ware_zone_mode`](./basedata.md#b-ware-zone)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `GENERAL` | `GENERAL` | 普通 |
| `BONDED` | `BONDED` | 保税 |

### `WareZoneTypeEnum` · 库区类型 {#ware-zone-type}

字典编码 `WARE_ZONE_TYPE`

关联字段 [`b_ware_zone.ware_zone_type`](./basedata.md#b-ware-zone)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `RECEIVING` | `RECEIVING` | 收货区 |
| `INSPECTION` | `INSPECTION` | 质检区 |
| `QUARANTINE` | `QUARANTINE` | 隔离区 |
| `STORAGE` | `STORAGE` | 存储区 |
| `PICKING` | `PICKING` | 拣货区 |
| `REVIEW` | `REVIEW` | 复核区 |
| `SHIPPING` | `SHIPPING` | 发货区 |
| `RETURN` | `RETURN` | 退货区 |
| `DEFECTIVE` | `DEFECTIVE` | 不良品区 |
| `STAGING` | `STAGING` | 暂存区 |
| `CROSSDOCK` | `CROSSDOCK` | 越库区 |
| `PACKING` | `PACKING` | 包装区 |

### `WareBinTypeEnum` · 库位类型 {#ware-bin-type}

字典编码 `WARE_BIN_TYPE`

关联字段 [`b_ware_bin.ware_bin_type`](./basedata.md#b-ware-bin)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `FLOOR` | `FLOOR` | 地面堆存位 |
| `PALLET` | `PALLET` | 托盘货架位 |
| `SHELF` | `SHELF` | 层板货架位 |
| `TOTE` | `TOTE` | 料箱库位 |
| `STACK` | `STACK` | 堆垛架位 |

### `VehicleTypeEnum` · 车辆类型 {#vehicle-type}

字典编码 `VEHICLE_TYPE`

关联字段 [`b_vehicle.vehicle_type`](./basedata.md#b-vehicle)、[`w_locin_order.vehicle_type`](./inbound.md#w-locin-order)、[`w_locin_job.vehicle_type`](./inbound.md#w-locin-job)、[`w_locout_order.vehicle_type`](./outbound.md#w-locout-order)、[`w_locout_job.vehicle_type`](./outbound.md#w-locout-job)、[`w_locout_load.vehicle_type`](./outbound.md#w-locout-load)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `GENERAL` | `GENERAL` | 普通货车 |
| `CONTAINER` | `CONTAINER` | 集装箱运输车 |
| `REFRIGERATED` | `REFRIGERATED` | 冷藏车 |
| `SPECIAL` | `SPECIAL` | 其他专用货车 |

### `ExpiryTypeEnum` · 有效期类型 {#expiry-type}

字典编码 `EXPIRY_TYPE`

关联字段 [`b_sku.expiry_type`](./basedata.md#b-sku)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `PRODUCTION` | `PRODUCTION` | 按生产日期起算 |
| `RECEIPT` | `RECEIPT` | 按入库日期起算 |

按入库日期计算时取实际收货日期。移仓或重新上架不重置效期。

### `QcStatusEnum` · 质检状态 {#qc-status}

字典编码 `QC_STATUS`

关联字段 [`w_locin_order_item.qc_status`](./inbound.md#w-locin-order-item)、[`w_locin_job_task_item.qc_status`](./inbound.md#w-locin-job-task-item)、[`w_locin_job_act_item.qc_status`](./inbound.md#w-locin-job-act-item)、[`w_stock_item.qc_status`](./stock.md#w-stock-item)、[`w_stock_event_item.qc_status`](./stock.md#w-stock-event-item)、[`w_locner_count_item.qc_status`](./internal.md#w-locner-count-item)、[`w_locout_order_item.qc_status`](./outbound.md#w-locout-order-item)、[`w_locout_job_task_item.qc_status`](./outbound.md#w-locout-job-task-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `NORMAL` | `NORMAL` | 正品 |
| `DEFECTIVE` | `DEFECTIVE` | 残次品 |

待判定时质检结论留空。普通拣货只分配已上架、质检为 `NORMAL` 且库位允许拣货的库存。

### `PackLevelEnum` · 包装层级 {#pack-level}

字典编码 `PACK_LEVEL`

关联字段 [`b_sku_barcode.pack_level`](./basedata.md#b-sku-barcode)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `MAIN` | `MAIN` | 主单位 |
| `INNER` | `INNER` | 内包装 |
| `OUTER` | `OUTER` | 外包装 |
| `PALLET` | `PALLET` | 托盘 |

### `ExtScopeEnum` · 扩展字段作用域 {#ext-scope}

字典编码 `EXT_SCOPE`

关联字段 [`b_ext_field_config.ext_scope`](./basedata.md#b-ext-field-config)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `PRODUCT` | `PRODUCT` | 商品 |
| `INBOUND` | `INBOUND` | 入库单据 |
| `OUTBOUND` | `OUTBOUND` | 出库单据 |
| `ITEM` | `ITEM` | 业务明细 |
| `LOAD` | `LOAD` | 装车单 |

### `ExtControlEnum` · 扩展字段控件 {#ext-control}

字典编码 `EXT_CONTROL`

关联字段 [`b_ext_field_config.control_type`](./basedata.md#b-ext-field-config)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `INPUT` | `INPUT` | 单行文本 |
| `TEXTAREA` | `TEXTAREA` | 多行文本 |
| `NUMBER` | `NUMBER` | 数值 |
| `DATE` | `DATE` | 日期 |
| `DATETIME` | `DATETIME` | 日期时间 |
| `SELECT` | `SELECT` | 下拉列表 |
| `RADIO` | `RADIO` | 单选 |
| `SWITCH` | `SWITCH` | 开关 |

### `JobModeEnum` · 作业方式 {#job-mode}

字典编码 `JOB_MODE`

关联字段 [`w_locin_job.job_mode`](./inbound.md#w-locin-job)、[`w_locout_job.job_mode`](./outbound.md#w-locout-job)、[`f_cost_rate.job_mode`](./cost.md#f-cost-rate)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `MANUAL` | `MANUAL` | 人工 |
| `JACK` | `JACK` | 托盘搬运车 |
| `FORKLIFT` | `FORKLIFT` | 叉车 |
| `CRANE` | `CRANE` | 吊机 |
| `CONVEYOR` | `CONVEYOR` | 输送线 |
| `AUTOMATED` | `AUTOMATED` | 自动化设备 |
| `MIXED` | `MIXED` | 混合作业 |

### `HandlingModeEnum` · 装卸方式 {#handling-mode}

字典编码 `HANDLING_MODE`

关联字段 [`w_locin_job.handling_mode`](./inbound.md#w-locin-job)、[`w_locout_job.handling_mode`](./outbound.md#w-locout-job)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `CONTAINER` | `CONTAINER` | 整柜作业 |
| `BULK` | `BULK` | 散货作业 |
| `PALLET` | `PALLET` | 托盘作业 |
| `PIECE` | `PIECE` | 件货作业 |
| `OTHER` | `OTHER` | 其他作业 |

### `MeasureDimensionEnum` · 作业计量维度 {#measure-dimension}

字典编码 `MEASURE_DIMENSION`

关联字段 [`b_pick_rule_item.measure_dimension`](./rule.md#b-pick-rule-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `PIECE` | `PIECE` | 件数 |
| `QUANTITY` | `QUANTITY` | 数量 |
| `VOLUME` | `VOLUME` | 体积 |
| `NET` | `NET` | 净重 |
| `GROSS` | `GROSS` | 毛重 |

### `MissingExpiryPolicyEnum` · 缺失有效期处理策略 {#missing-expiry-policy}

字典编码 `MISSING_EXPIRY_POLICY`

关联字段 [`b_pick_rule_item.missing_expiry_policy`](./rule.md#b-pick-rule-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `REJECT` | `REJECT` | 排除 |
| `LAST` | `LAST` | 排最后 |

## 入库与出库

### `LocinTypeEnum` · 入库类型 {#locin-type}

字典编码 `LOCIN_TYPE`

关联字段 [`w_locin_order.locin_type`](./inbound.md#w-locin-order)、[`w_locin_job.locin_type`](./inbound.md#w-locin-job)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `CONSIGNMENT` | `CONSIGNMENT` | 委托入库 |
| `PURCHASE` | `PURCHASE` | 采购入库 |
| `TRANSFER` | `TRANSFER` | 调拨入库 |
| `RETURN` | `RETURN` | 销售/售后退货入库 |
| `CROSSDOCK` | `CROSSDOCK` | 越库入库 |
| `GAIN` | `GAIN` | 盘盈入库 |
| `OTHER` | `OTHER` | 其他入库 |

### `LocinStatusEnum` · 入库状态 {#locin-status}

字典编码 `LOCIN_STATUS`

关联字段 [`w_locin_order.locin_status`](./inbound.md#w-locin-order)、[`w_locin_job.locin_status`](./inbound.md#w-locin-job)、[`w_locin_job_task_item.locin_status`](./inbound.md#w-locin-job-task-item)、[`w_locin_job_act_item.locin_status`](./inbound.md#w-locin-job-act-item)、[`w_locin_job_plan_item.locin_status`](./inbound.md#w-locin-job-plan-item)、[`w_locin_job_put_item.locin_status`](./inbound.md#w-locin-job-put-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `VOID` | `-100` | 作废 |
| `DRAFT` | `0` | 暂存 |
| `AUDITED` | `10` | 已审核 |
| `ASSIGNING` | `15` | 部分任务 |
| `ASSIGNED` | `20` | 任务完成 |
| `RECEIVING` | `35` | 部分收货 |
| `RECEIVED` | `40` | 收货完成 |
| `STORING` | `55` | 部分上架 |
| `STORED` | `60` | 上架完成 |

订单按已下达任务量计算进度。作业及任务按实际收货量和上架量分别判断部分完成或全部完成。

### `LocinAttachmentEnum` · 入库附件类型 {#locin-attachment}

字典编码 `LOCIN_ATTACHMENT`

关联字段 [`w_locin_job_attachment.attachment_type`](./inbound.md#w-locin-job-attachment)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `RECEIVING` | `RECEIVING` | 收货照片 |
| `PUTAWAY` | `PUTAWAY` | 上架照片 |
| `DOCUMENT` | `DOCUMENT` | 单据 |
| `OTHER` | `OTHER` | 其他 |

### `LocoutTypeEnum` · 出库类型 {#locout-type}

字典编码 `LOCOUT_TYPE`

关联字段 [`w_locout_order.locout_type`](./outbound.md#w-locout-order)、[`w_locout_job.locout_type`](./outbound.md#w-locout-job)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `CONSIGNMENT` | `CONSIGNMENT` | 委托出库 |
| `SALES` | `SALES` | 销售出库 |
| `RETURN` | `RETURN` | 供应商退货出库 |
| `TRANSFER` | `TRANSFER` | 调拨出库 |
| `CROSSDOCK` | `CROSSDOCK` | 越库出库 |
| `LOSS` | `LOSS` | 盘亏出库 |
| `OTHER` | `OTHER` | 其他出库 |

### `LocoutOrderStatusEnum` · 出库订单状态 {#locout-order-status}

字典编码 `LOCOUT_ORDER_STATUS`

关联字段 [`w_locout_order.locout_status`](./outbound.md#w-locout-order)、[`w_locout_order_item.locout_status`](./outbound.md#w-locout-order-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `VOID` | `-100` | 作废 |
| `DRAFT` | `0` | 暂存 |
| `AUDITED` | `10` | 已审核 |
| `ASSIGNING` | `15` | 部分下达 |
| `ASSIGNED` | `20` | 下达完成 |

### `WaveStatusEnum` · 拣货波次状态 {#wave-status}

字典编码 `WAVE_STATUS`

关联字段 [`w_locout_job_wave.wave_status`](./outbound.md#w-locout-job-wave)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `VOID` | `-100` | 作废 |
| `DRAFT` | `0` | 暂存 |
| `AUDITED` | `10` | 已审核 |
| `PICKING` | `50` | 拣货中 |
| `PICKED` | `100` | 拣货完成 |

### `LocoutStatusEnum` · 出库状态 {#locout-status}

字典编码 `LOCOUT_STATUS`

关联字段 [`w_locout_job.locout_status`](./outbound.md#w-locout-job)、[`w_locout_job_task_item.locout_status`](./outbound.md#w-locout-job-task-item)、[`w_locout_job_pick_item.locout_status`](./outbound.md#w-locout-job-pick-item)、[`w_locout_job_review_item.locout_status`](./outbound.md#w-locout-job-review-item)、[`w_locout_load.locout_status`](./outbound.md#w-locout-load)、[`w_locout_load_item.locout_status`](./outbound.md#w-locout-load-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `VOID` | `-100` | 作废 |
| `DRAFT` | `0` | 暂存 |
| `AUDITED` | `10` | 已审核 |
| `ALLOCATING` | `15` | 部分分配 |
| `ALLOCATED` | `20` | 分配完成 |
| `PICKING` | `25` | 部分拣货 |
| `PICKED` | `30` | 拣货完成 |
| `REVIEWING` | `45` | 部分复核 |
| `REVIEWED` | `50` | 复核完成 |
| `LOADING` | `65` | 部分装车 |
| `LOADED` | `70` | 装车完成 |

装车单和装车明细只允许 `-100`、`0`、`70`。部分装车时，本次确认的装车单为 `70`，仍有待装量的来源作业为 `65`。最后一批装完后，作业以 `70` 结束。

### `LocoutAttachmentEnum` · 出库附件类型 {#locout-attachment}

字典编码 `LOCOUT_ATTACHMENT`

关联字段 [`w_locout_job_attachment.attachment_type`](./outbound.md#w-locout-job-attachment)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `PICKING` | `PICKING` | 拣货照片 |
| `REVIEW` | `REVIEW` | 复核照片 |
| `LOADING` | `LOADING` | 装车照片 |
| `DOCUMENT` | `DOCUMENT` | 单据 |
| `OTHER` | `OTHER` | 其他 |

### `ReviewModeEnum` · 复核方式 {#review-mode}

字典编码 `REVIEW_MODE`

关联字段 [`w_locout_job_review_item.review_mode`](./outbound.md#w-locout-job-review-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `AUTO` | `AUTO` | 自动复核 |
| `PACKING` | `PACKING` | 打包复核 |

### `LoadSelectionEnum` · 装车挑选方式 {#load-selection}

字典编码 `LOAD_SELECTION`

关联字段 [`w_locout_load.selection_mode`](./outbound.md#w-locout-load)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `JOB` | `JOB` | 按作业单 |
| `REVIEW` | `REVIEW` | 按复核明细 |

`JOB` 必须一次装完所选作业的全部待装量。`REVIEW` 允许按复核明细分批装车。

## 库存与库内管理

### `StockChangeEnum` · 库存变动类型 {#stock-change}

字典编码 `STOCK_CHANGE`

关联字段 [`w_stock_event_item.change_type`](./stock.md#w-stock-event-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `RECEIVE` | `RECEIVE` | 入库收货 |
| `PUTAWAY` | `PUTAWAY` | 入库上架 |
| `RESERVE` | `RESERVE` | 出库占用 |
| `RELEASE` | `RELEASE` | 释放占用 |
| `PICK` | `PICK` | 拣货转出 |
| `STAGE` | `STAGE` | 拣货转入复核区 |
| `LOAD` | `LOAD` | 装车出库 |
| `ROLLBACK` | `ROLLBACK` | 出库撤销回库 |
| `LOCK` | `LOCK` | 移仓占用 |
| `UNLOCK` | `UNLOCK` | 取消移仓占用 |
| `REMOVE` | `REMOVE` | 移仓转出 |
| `PLACE` | `PLACE` | 移仓转入 |
| `FREEZE` | `FREEZE` | 库存冻结 |
| `UNFREEZE` | `UNFREEZE` | 库存解冻 |
| `GAIN` | `GAIN` | 盘盈 |
| `LOSS` | `LOSS` | 盘亏 |

收货增加在库量。上架、拣货和移仓的转出与转入按组记账，仓内总量守恒。装车确认时按实装量同时扣减在库和占用。撤销回库仅适用于允许撤销的拣货操作，已确认装车单不可作废。

### `StockStageEnum` · 库存存放状态 {#stock-stage}

字典编码 `STOCK_STAGE`

关联字段 [`w_stock_item.stock_stage`](./stock.md#w-stock-item)、[`w_stock_event_item.stock_stage`](./stock.md#w-stock-event-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `RECEIVING` | `RECEIVING` | 待上架 |
| `STORED` | `STORED` | 已上架 |
| `REVIEW` | `REVIEW` | 待复核或装车 |

复核区的库存仍在库且保留任务占用。复核完成和暂存装车均不扣减库存。

### `LocnerMoveTypeEnum` · 移仓类型 {#locner-move-type}

字典编码 `LOCNER_MOVE_TYPE`

关联字段 [`w_locner_move.locner_move_type`](./internal.md#w-locner-move)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `MANUAL` | `MANUAL` | 人工移仓 |
| `REPLENISHMENT` | `REPLENISHMENT` | 拣选位补货 |
| `CONSOLIDATION` | `CONSOLIDATION` | 库存合并 |
| `RELOCATION` | `RELOCATION` | 库位优化 |
| `QUARANTINE` | `QUARANTINE` | 转入隔离区 |
| `RELEASE` | `RELEASE` | 移出隔离区 |
| `OTHER` | `OTHER` | 其他移仓 |

### `LocnerMoveStatusEnum` · 移仓状态 {#locner-move-status}

字典编码 `LOCNER_MOVE_STATUS`

关联字段 [`w_locner_move.locner_move_status`](./internal.md#w-locner-move)、[`w_locner_move_item.locner_move_status`](./internal.md#w-locner-move-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `VOID` | `-100` | 作废 |
| `DRAFT` | `0` | 暂存 |
| `AUDITED` | `10` | 已审核 |
| `MOVING` | `50` | 部分移仓 |
| `COMPLETED` | `100` | 已完成 |

### `LocnerCountTypeEnum` · 盘点类型 {#locner-count-type}

字典编码 `LOCNER_COUNT_TYPE`

关联字段 [`w_locner_count.locner_count_type`](./internal.md#w-locner-count)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `MONTHLY` | `MONTHLY` | 月盘 |
| `ANNUAL` | `ANNUAL` | 年盘 |
| `RECOUNT` | `RECOUNT` | 复盘 |
| `MOVEMENT` | `MOVEMENT` | 异动盘 |

### `LocnerCountMethodEnum` · 盘点方法 {#locner-count-method}

字典编码 `LOCNER_COUNT_METHOD`

关联字段 [`w_locner_count.locner_count_method`](./internal.md#w-locner-count)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `OPEN` | `OPEN` | 明盘 |
| `BLIND` | `BLIND` | 盲盘 |

### `LocnerCountStatusEnum` · 盘点状态 {#locner-count-status}

字典编码 `LOCNER_COUNT_STATUS`

关联字段 [`w_locner_count.locner_count_status`](./internal.md#w-locner-count)、[`w_locner_count_item.locner_count_status`](./internal.md#w-locner-count-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `VOID` | `-100` | 作废 |
| `DRAFT` | `0` | 暂存 |
| `PLANNED` | `10` | 已计划 |
| `COUNTED` | `50` | 盘点完成 |
| `COMPLETED` | `100` | 已完成 |

### `LocnerFrozenTypeEnum` · 冻结类型 {#locner-frozen-type}

字典编码 `LOCNER_FROZEN_TYPE`

关联字段 [`w_locner_frozen.locner_frozen_type`](./internal.md#w-locner-frozen)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `MANUAL` | `MANUAL` | 人工冻结 |
| `INSPECTION` | `INSPECTION` | 质检冻结 |
| `CUSTOMS` | `CUSTOMS` | 海关/监管冻结 |
| `DAMAGE` | `DAMAGE` | 破损冻结 |
| `EXPIRY` | `EXPIRY` | 临期/过期冻结 |
| `COUNT` | `COUNT` | 盘点冻结 |
| `DISPUTE` | `DISPUTE` | 争议冻结 |
| `OTHER` | `OTHER` | 其他冻结 |

### `LocnerFrozenStatusEnum` · 冻结状态 {#locner-frozen-status}

字典编码 `LOCNER_FROZEN_STATUS`

关联字段 [`w_locner_frozen.locner_frozen_status`](./internal.md#w-locner-frozen)、[`w_locner_frozen_item.locner_frozen_status`](./internal.md#w-locner-frozen-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `VOID` | `-100` | 作废 |
| `DRAFT` | `0` | 暂存 |
| `FROZEN` | `50` | 已冻结 |
| `RELEASING` | `80` | 部分解冻 |
| `RELEASED` | `100` | 已全部解冻 |

## 合同与费用

### `CostModeEnum` · 计费模式 {#cost-mode}

字典编码 `COST_MODE`

关联字段 [`f_cost_rate.cost_mode`](./cost.md#f-cost-rate)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `CONTAINER` | `CONTAINER` | 柜装计费 |
| `BULK` | `BULK` | 散货计费 |
| `ORDER` | `ORDER` | 单票计费 |

### `CostBasisEnum` · 计费依据 {#cost-basis}

字典编码 `COST_BASIS`

关联字段 [`f_cost_rate.cost_basis`](./cost.md#f-cost-rate)、[`f_cost_rent_day.cost_basis`](./cost.md#f-cost-rent-day)、[`f_cost_item.cost_basis`](./cost.md#f-cost-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `PIECE` | `PIECE` | 件数 |
| `QUANTITY` | `QUANTITY` | 数量 |
| `NET` | `NET` | 净重 |
| `GROSS` | `GROSS` | 毛重 |
| `VOLUME` | `VOLUME` | 体积 |
| `PALLET` | `PALLET` | 托盘数 |
| `CONTAINER` | `CONTAINER` | 柜数 |
| `ORDER` | `ORDER` | 单票数（按作业单） |
| `JOB` | `JOB` | 作业单数 |
| `FIXED` | `FIXED` | 固定金额 |

### `CostNodeEnum` · 计费业务节点 {#cost-node}

字典编码 `COST_NODE`

关联字段 [`f_cost_rate.business_nodes`](./cost.md#f-cost-rate)、[`f_cost_item.business_node`](./cost.md#f-cost-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `UNSTUFFING` | `UNSTUFFING` | 拆柜 |
| `UNLOADING` | `UNLOADING` | 卸货 |
| `RECEIVING` | `RECEIVING` | 收货 |
| `TALLYING` | `TALLYING` | 理货 |
| `SORTING` | `SORTING` | 分拣 |
| `LABELING` | `LABELING` | 贴标 |
| `PALLETIZING` | `PALLETIZING` | 码托 |
| `DEPALLETIZING` | `DEPALLETIZING` | 拆托 |
| `WRAPPING` | `WRAPPING` | 缠膜 |
| `PUTAWAY` | `PUTAWAY` | 上架 |
| `REPLENISHMENT` | `REPLENISHMENT` | 补货 |
| `PICKING` | `PICKING` | 拣货 |
| `REVIEWING` | `REVIEWING` | 复核 |
| `PACKING` | `PACKING` | 包装 |
| `KITTING` | `KITTING` | 组套 |
| `STUFFING` | `STUFFING` | 装柜 |
| `LOADING` | `LOADING` | 装车 |
| `CROSSDOCK` | `CROSSDOCK` | 越库搬运 |
| `MOVING` | `MOVING` | 移仓 |
| `STORAGE` | `STORAGE` | 仓储 |
| `OTHER` | `OTHER` | 其他操作 |

费率的 `business_nodes` 使用 JSON 字符串数组，逐项校验。每条费用明细的 `business_node` 只保存一个节点。装车作业费使用 `LOADING`，仓租使用 `STORAGE`。

### `CostRateCodeEnum` · 费率代码 {#cost-rate-code}

字典编码 `COST_RATE_CODE`

关联字段 [`f_cost_rate.cost_rate_code`](./cost.md#f-cost-rate)、[`f_cost_item.cost_rate_code`](./cost.md#f-cost-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `PUTAWAY` | `PUTAWAY` | 上架入库费 |
| `FREEZING` | `FREEZING` | 日冻费 |
| `INBOUND` | `INBOUND` | 进货作业费 |
| `SORTING` | `SORTING` | 分拣费 |
| `OUTBOUND` | `OUTBOUND` | 出货作业费 |
| `THROUGHPUT` | `THROUGHPUT` | 进出费 |
| `RENT` | `RENT` | 仓租费 |
| `PROCESSING` | `PROCESSING` | 加工处理费 |
| `LABELING` | `LABELING` | 包装贴标费 |
| `CARTON` | `CARTON` | 外箱贴标费 |
| `HANDLING` | `HANDLING` | 装卸费 |
| `ORDER` | `ORDER` | 订单处理费 |
| `UNLOADING` | `UNLOADING` | 卸货费 |
| `UNSTUFFING` | `UNSTUFFING` | 卸柜操作费 |
| `LOADING` | `LOADING` | 装车操作费 |
| `OPERATION` | `OPERATION` | 操作费 |
| `REFREEZING` | `REFREEZING` | 复冻费 |
| `STORAGE` | `STORAGE` | 堆存费 |
| `PICKING` | `PICKING` | 下架出库费 |
| `FORKLIFT` | `FORKLIFT` | 叉车费 |
| `LABOR` | `LABOR` | 人工费 |
| `COLLECTION` | `COLLECTION` | 现场代收 |
| `TRANSFER` | `TRANSFER` | 货权转移费 |
| `OVERTIME` | `OVERTIME` | 加班费 |
| `WIPING` | `WIPING` | 擦包费 |
| `STUFFING` | `STUFFING` | 场装费 |
| `OTHER` | `OTHER` | 其他费用 |

费率代码区分收费项目。例如仓租费的费率代码为 `RENT`，对应的计费节点为 `STORAGE`。堆存费的费率代码为 `STORAGE`。

### `CostJobTypeEnum` · 费用作业类型 {#cost-job-type}

字典编码 `COST_JOB_TYPE`

关联字段 [`f_cost_item.loc_job_type`](./cost.md#f-cost-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `INBOUND` | `INBOUND` | 入库作业 |
| `OUTBOUND` | `OUTBOUND` | 出库作业 |
| `MOVE` | `MOVE` | 库存移仓 |

仓租费用直接关联每日仓租依据。手工费用按实际来源填写，没有对应作业时留空。

### `CostGenerationEnum` · 费用生成方式 {#cost-generation}

字典编码 `COST_GENERATION`

关联字段 [`f_cost_item.generation_type`](./cost.md#f-cost-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `AUTOMATIC` | `AUTOMATIC` | 系统自动生成 |
| `MANUAL` | `MANUAL` | 人工录入 |
| `RECALCULATED` | `RECALCULATED` | 重新计费生成 |

### `CostDirectionEnum` · 费用收支方向 {#cost-direction}

字典编码 `COST_DIRECTION`

关联字段 [`f_cost_rate.ie_tag`](./cost.md#f-cost-rate)、[`f_cost_item.ie_tag`](./cost.md#f-cost-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `INCOME` | `1` | 收入 |
| `EXPENSE` | `-1` | 支出 |

费率与合同的收支方向一致。收入与支出独立出单，补差或冲减保持原方向。

### `RentMethodEnum` · 仓租计量方式 {#rent-method}

字典编码 `RENT_METHOD`

关联字段 [`f_cost_contract.rent_method`](./cost.md#f-cost-contract)、[`f_cost_rent_day.rent_method`](./cost.md#f-cost-rent-day)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `CLOSING` | `CLOSING` | 日末结存 |
| `OCCUPIED` | `OCCUPIED` | 当日占用 |
| `PEAK` | `PEAK` | 日内峰值 |

同一计费日保留日末结存、当日占用和日内峰值，按合同选定其中一项计租。这里的当日占用指当日存放过的数量，与出库任务的库存占用分别核算。

### `ChargeScopeEnum` · 计费范围 {#charge-scope}

字典编码 `CHARGE_SCOPE`

关联字段 [`f_cost_rate.charge_scope`](./cost.md#f-cost-rate)、[`f_cost_item.charge_scope`](./cost.md#f-cost-item)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `EVENT` | `EVENT` | 按次计费 |
| `JOB` | `JOB` | 整单计费 |
| `PERIOD` | `PERIOD` | 账期计费 |

### `CostFormulaEnum` · 计价方式 {#cost-formula}

字典编码 `COST_FORMULA`

关联字段 [`f_cost_rate.formula_code`](./cost.md#f-cost-rate)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `STANDARD` | `STANDARD` | 普通计价 |
| `FIXED` | `FIXED` | 固定金额 |
| `TIER` | `TIER` | 整量阶梯 |
| `PROGRESSIVE` | `PROGRESSIVE` | 分段累进 |

### `RentStartEnum` · 免租起算方式 {#rent-start}

字典编码 `RENT_START`

关联字段 [`f_cost_contract.rent_start`](./cost.md#f-cost-contract)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `RECEIPT` | `RECEIPT` | 收货当日起算 |
| `NEXT` | `NEXT` | 收货次日起算 |

### `MinimumCycleEnum` · 仓租保底周期 {#minimum-cycle}

字典编码 `MINIMUM_CYCLE`

关联字段 [`f_cost_rate.minimum_cycle`](./cost.md#f-cost-rate)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `DAILY` | `DAILY` | 按日 |
| `PERIOD` | `PERIOD` | 按账期 |

### `CostTypeEnum` · 费用单类型 {#cost-type}

字典编码 `COST_TYPE`

关联字段 [`f_cost.cost_type`](./cost.md#f-cost)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `NORMAL` | `NORMAL` | 正常费用 |
| `ADJUSTMENT` | `ADJUSTMENT` | 差额调整 |

### `CostStatusEnum` · 费用单状态 {#cost-status}

字典编码 `COST_STATUS`

关联字段 [`f_cost.cost_status`](./cost.md#f-cost)

| 枚举项 | 编码 | 中文名称 |
| --- | --- | --- |
| `VOID` | `-100` | 作废 |
| `DRAFT` | `0` | 暂存 |
| `AUDITED` | `10` | 已审核 |
| `PENDING` | `20` | 待客户确认 |
| `DISPUTED` | `30` | 客户异议 |
| `CONFIRMED` | `100` | 对账完成 |
