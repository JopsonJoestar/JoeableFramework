---
pageClass: ecwms-dictionary
---

# 基础资料字段字典

运营方统一维护单位、国别和币别。单位类型约束字段用途，业务单据保留当时的编码、包装和计量换算。仓库通过服务关系选取委托人，商品目录按委托人共享，货权在实际明细中区分。

| 编码来源 | 可使用的字段 | 校验 |
| --- | --- | --- |
| 计量单位 | `weight_unit`、`size_unit`、`area_unit`、`volume_unit` | 分别限定为 W、L、A、V，固定换算须同一基准 |
| 计量单位 | `qty_unit`、`piece_unit`、包装各层、`cost_unit` | 主单位与商品一致。件数和包装检查包装层级，计费检查计量依据 |
| 国别 | `country_code`、`consignee_country_code` | 分别取客户国别、商品默认产地、实物产地或收货目的地 |
| 币别 | `currency_code` | 账户、货价、合同和收付均保留独立的业务币别 |

[扩展字段作用域](./enums.md#ext-scope)按业务对象确定。商品主档用 `PRODUCT`，入库和出库单据分别用 `INBOUND`、`OUTBOUND`，业务明细用 `ITEM`，装车单用 `LOAD`。只保存配置允许的属性，取值限于文本、整数、小数、布尔、日期和日期时间六种标量。

[表结构约定](./conventions.md) · [查看关系图](./relationship.md#basedata) · [全部业务表](./index.md)

## 计量单位表 · `b_unit` {#b-unit}

每个海关计量单位代码一行。数量、其他类也可用来表示包装和时间。

新建时确定类型和代码。固定换算直接指向同类基准，基准本身留空并取系数 1。无固定换算的单位两列均留空。引用后的换算调整只影响新单。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `unit_id` | `CHAR(32)` | 无 | 计量单位主键 |
| `unit_code` | `CHAR(3)` | `NULL` | 海关计量单位代码 |
| `unit_name` | `VARCHAR(50)` | `NULL` | 单位中文名称 |
| `unit_name_en` | `VARCHAR(100)` | `NULL` | 单位英文名称 |
| `unit_symbol` | `VARCHAR(30)` | `NULL` | 单位符号 |
| `unit_type` | `CHAR(1)` | `NULL` | 单位类型 · [UnitTypeEnum](./enums.md#unit-type) |
| `base_unit_id` | `CHAR(32)` | `NULL` | 基准计量单位主键 → [`b_unit`](#b-unit) |
| `conversion_rate` | `DECIMAL(30,12)` | `NULL` | 每单位折合的基准量 |
| `decimal_places` | `TINYINT` | `NULL` | 数量小数位数 |
| `sort_no` | `INT` | `NULL` | 排序号 |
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
| 永久唯一 | `uk_unit_code` | `unit_code` |
| 普通 | `idx_b_unit_type` | `unit_type, enabled, deleted, sort_no` |
| 普通 | `idx_b_unit_base` | `base_unit_id, deleted` |

- `chk_unit_rate` 要求 `conversion_rate > 0`。
- `chk_unit_decimals` 要求 `decimal_places BETWEEN 0 AND 6`。

## 国别表 · `b_country` {#b-country}

每个海关国别或地区代码一行。

维护中英文名和可核实的 ISO 对照。客户地址、商品默认产地、收货实物产地和收货目的地分别选用。停用后保留历史映射。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `country_id` | `CHAR(32)` | 无 | 国别主键 |
| `country_code` | `CHAR(3)` | `NULL` | 海关国别代码 |
| `country_name` | `VARCHAR(100)` | `NULL` | 国别中文名称 |
| `country_name_en` | `VARCHAR(200)` | `NULL` | 国别英文名称 |
| `iso_alpha2` | `CHAR(2)` | `NULL` | ISO两位字母代码 |
| `iso_alpha3` | `CHAR(3)` | `NULL` | ISO三位字母代码 |
| `iso_numeric` | `CHAR(3)` | `NULL` | ISO三位数字代码 |
| `help_code` | `VARCHAR(100)` | `NULL` | 助记码 |
| `sort_no` | `INT` | `NULL` | 排序号 |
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
| 永久唯一 | `uk_country_code` | `country_code` |
| 普通 | `idx_b_country_alpha2` | `iso_alpha2, deleted` |
| 普通 | `idx_b_country_alpha3` | `iso_alpha3, deleted` |
| 普通 | `idx_b_country_help` | `help_code, deleted` |
| 普通 | `idx_b_country_list` | `enabled, deleted, sort_no` |

## 币别表 · `b_currency` {#b-currency}

每个海关币别代码一行。

登记标准代码及结算精度。停用不改历史单据。计费确认时复制小数位，重查历史金额不再按当前精度取舍。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `currency_id` | `CHAR(32)` | 无 | 币别主键 |
| `currency_code` | `CHAR(3)` | `NULL` | 海关币别代码 |
| `currency_name` | `VARCHAR(50)` | `NULL` | 币别中文名称 |
| `currency_name_en` | `VARCHAR(100)` | `NULL` | 币别英文名称 |
| `iso_code` | `CHAR(3)` | `NULL` | ISO三位字母代码 |
| `iso_numeric` | `CHAR(3)` | `NULL` | ISO三位数字代码 |
| `currency_symbol` | `VARCHAR(20)` | `NULL` | 货币符号 |
| `decimal_places` | `TINYINT` | `NULL` | 金额小数位数 |
| `sort_no` | `INT` | `NULL` | 排序号 |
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
| 永久唯一 | `uk_currency_code` | `currency_code` |
| 普通 | `idx_b_currency_iso` | `iso_code, deleted` |
| 普通 | `idx_b_currency_list` | `enabled, deleted, sort_no` |

- `chk_currency_decimals` 要求 `decimal_places BETWEEN 0 AND 6`。

## 客户表 · `b_customer` {#b-customer}

一个法人、经营单位或业务伙伴一行，可同时承担多种角色。

由归属组织维护。上级仅表达隶属关系，服务关系由客户关系表维护。启停不影响过去的订单、账号及费用快照。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `customer_id` | `CHAR(32)` | 无 | 客户主键 |
| `customer_code` | `VARCHAR(50)` | `NULL` | 客户代码 |
| `customer_name` | `VARCHAR(100)` | `NULL` | 客户名称 |
| `customer_name_cn` | `VARCHAR(255)` | `NULL` | 客户中文名称 |
| `customer_name_en` | `VARCHAR(255)` | `NULL` | 客户英文名称 |
| `help_code` | `VARCHAR(255)` | `NULL` | 助记码 |
| `country_code` | `CHAR(3)` | `NULL` | 国别代码 → [`b_country`](#b-country).`country_code` |
| `postal_code` | `VARCHAR(20)` | `NULL` | 邮政编码 |
| `address` | `VARCHAR(500)` | `NULL` | 地址 |
| `parent_customer_id` | `CHAR(32)` | `NULL` | 父级客户主键 → [`b_customer`](#b-customer) |
| `internal` | `BIT(1)` | `NULL` | 是否内部客户 |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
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
| 有效记录唯一 | `uk_customer_code_deleted` | `customer_code, deleted` |
| 普通 | `idx_b_customer_parent` | `parent_customer_id, deleted` |
| 普通 | `idx_b_customer_name` | `customer_name, deleted` |
| 普通 | `idx_b_customer_help` | `help_code, deleted` |
| 普通 | `idx_b_customer_org` | `sys_org_code, deleted, create_time` |

## 客户角色表 · `b_customer_role` {#b-customer-role}

每个客户的一种业务角色一行。

授予时新增，撤销前检查有效关系、商品和未结业务。角色决定业务选择范围，与登录岗位权限分开管理。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `customer_role_id` | `CHAR(32)` | 无 | 客户角色主键 |
| `customer_id` | `CHAR(32)` | `NULL` | 客户主键 → [`b_customer`](#b-customer) |
| `customer_type` | `VARCHAR(30)` | `NULL` | 客户类型 · [CustomerTypeEnum](./enums.md#customer-type) |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 有效记录唯一 | `uk_customer_role_deleted` | `customer_id, customer_type, deleted` |
| 普通 | `idx_b_customer_role_type` | `customer_type, deleted, customer_id` |

## 客户关系表 · `b_customer_relation` {#b-customer-relation}

一条委托人与合作方在指定角色下的关系。

委托人和合作方均来自客户资料。相同客户可以自有货权，仍需具有相应角色。停用时保留历史单据对双方的引用。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `customer_relation_id` | `CHAR(32)` | 无 | 客户关系主键 |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](#b-customer) |
| `customer_id` | `CHAR(32)` | `NULL` | 关联客户主键 → [`b_customer`](#b-customer) |
| `customer_type` | `VARCHAR(30)` | `NULL` | 关联客户承担的角色 · [CustomerTypeEnum](./enums.md#customer-type) |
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
| 有效记录唯一 | `uk_customer_relation_deleted` | `entruster_id, customer_id, customer_type, deleted` |
| 普通 | `idx_b_customer_relation_related` | `customer_id, customer_type, deleted` |

## 客户联系人表 · `b_customer_contact` {#b-customer-contact}

一个客户的一名联系人。

随客户维护。业务确认时将实际使用的姓名和电话写入单据，后续修改不回填历史。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `customer_contact_id` | `CHAR(32)` | 无 | 客户联系人主键 |
| `customer_id` | `CHAR(32)` | `NULL` | 客户主键 → [`b_customer`](#b-customer) |
| `contact_name` | `VARCHAR(100)` | `NULL` | 联系人姓名 |
| `contact_name_en` | `VARCHAR(100)` | `NULL` | 联系人英文姓名 |
| `gender` | `CHAR(1)` | `NULL` | 性别 · [GenderEnum](./enums.md#gender) |
| `duty` | `VARCHAR(100)` | `NULL` | 职务 |
| `phone` | `VARCHAR(50)` | `NULL` | 电话 |
| `mobile` | `VARCHAR(50)` | `NULL` | 手机 |
| `fax` | `VARCHAR(50)` | `NULL` | 传真 |
| `email` | `VARCHAR(255)` | `NULL` | 电子邮箱 |
| `remark` | `VARCHAR(500)` | `NULL` | 备注 |
| `create_id` | `CHAR(32)` | `NULL` | 创建人主键 · `sys_user` |
| `create_time` | `DATETIME(3)` | `NULL` | 创建时间 |
| `update_id` | `CHAR(32)` | `NULL` | 最近更新人主键 · `sys_user` |
| `update_time` | `DATETIME(3)` | `NULL` | 最近更新时间 |
| `version` | `BIGINT` | `0` | 乐观锁版本号 |
| `deleted` | `BIT(1)` | `b'0'` | 0 有效，NULL 已删除 |

| 索引范围 | 名称 | 列顺序 |
| --- | --- | --- |
| 普通 | `idx_b_customer_contact_customer` | `customer_id, deleted, create_time` |

## 客户银行账户表 · `b_customer_bank` {#b-customer-bank}

一个客户在一个币别下的一条收付款账户。

变更默认账户时，在同一事务内按客户和币别切换。在用账号只允许停用，账号属敏感资料，查询结果按权限脱敏。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `customer_bank_id` | `CHAR(32)` | 无 | 客户银行账户主键 |
| `customer_id` | `CHAR(32)` | `NULL` | 客户主键 → [`b_customer`](#b-customer) |
| `bank_name_cn` | `VARCHAR(100)` | `NULL` | 银行中文名称 |
| `bank_name_en` | `VARCHAR(100)` | `NULL` | 银行英文名称 |
| `account_no` | `VARCHAR(100)` | `NULL` | 银行账号 |
| `account_name_cn` | `VARCHAR(255)` | `NULL` | 账户中文名称 |
| `account_name_en` | `VARCHAR(255)` | `NULL` | 账户英文名称 |
| `currency_code` | `CHAR(3)` | `NULL` | 币别代码 → [`b_currency`](#b-currency).`currency_code` |
| `defaulted` | `BIT(1)` | `b'0'` | 是否本币别默认账户 |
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
| 有效记录唯一 | `uk_customer_account_deleted` | `customer_id, currency_code, account_no, deleted` |
| 普通 | `idx_b_customer_bank_default` | `customer_id, currency_code, deleted, enabled, defaulted` |

## 车辆表 · `b_vehicle` {#b-vehicle}

一辆可用于装卸的车辆。

按车牌维护车型和默认司机信息。确认装车时检查有效车辆，快照保存当次驾驶员。登记证件号仅供授权岗位查阅。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `vehicle_id` | `CHAR(32)` | 无 | 车辆主键 |
| `company_name` | `VARCHAR(255)` | `NULL` | 公司名称 |
| `vehicle_no` | `VARCHAR(50)` | `NULL` | 车牌号 |
| `vehicle_type` | `VARCHAR(30)` | `NULL` | 车辆类型代码 · [VehicleTypeEnum](./enums.md#vehicle-type) |
| `driver_name` | `VARCHAR(100)` | `NULL` | 司机姓名 |
| `driver_id_card` | `VARCHAR(50)` | `NULL` | 司机身份证号 |
| `driver_phone` | `VARCHAR(50)` | `NULL` | 司机电话 |
| `vehicle_weight` | `DECIMAL(18,6)` | `NULL` | 车辆重量 |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](#b-unit).`unit_code` |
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
| 有效记录唯一 | `uk_vehicle_no_deleted` | `vehicle_no, deleted` |
| 普通 | `idx_b_vehicle_company` | `company_name, deleted` |

## 仓库表 · `b_warehouse` {#b-warehouse}

一个实际运营的仓库，固定归属一个系统组织。

选择有效组织后由服务端保存组织主键和路径。已发生业务后锁定归属与业务时区，账册等监管信息在收货时快照。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `warehouse_id` | `CHAR(32)` | 无 | 仓库主键 |
| `warehouse_code` | `VARCHAR(50)` | `NULL` | 仓库代码 |
| `warehouse_name` | `VARCHAR(100)` | `NULL` | 仓库名称 |
| `record_code` | `VARCHAR(50)` | `NULL` | 备案代码 |
| `customs_ems_no` | `VARCHAR(100)` | `NULL` | 海关账册号 |
| `sys_org_id` | `CHAR(32)` | `NULL` | 归属组织主键 → [`sys_org.sys_org_id`](../../admin/architecture/data-model.md) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
| `time_zone` | `VARCHAR(64)` | `NULL` | 仓库业务时区 |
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
| 有效记录唯一 | `uk_warehouse_code_deleted` | `warehouse_code, deleted` |
| 普通 | `idx_b_warehouse_record` | `record_code, deleted` |
| 普通 | `idx_b_warehouse_owner` | `sys_org_id, deleted` |
| 普通 | `idx_b_warehouse_org` | `sys_org_code, deleted, create_time` |

## 仓库委托人关系表 · `b_warehouse_entruster` {#b-warehouse-entruster}

一座仓库可服务的一名委托人。

开通时校验客户角色。停用阻止新业务，不中断已确认的在库货物追溯。查询主表范围取仓库组织。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `warehouse_entruster_id` | `CHAR(32)` | 无 | 仓库委托人关系主键 |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](#b-warehouse) |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](#b-customer) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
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
| 有效记录唯一 | `uk_warehouse_entruster_deleted` | `warehouse_id, entruster_id, deleted` |
| 普通 | `idx_b_warehouse_entruster_entruster` | `entruster_id, deleted, enabled` |
| 普通 | `idx_b_warehouse_entruster_org` | `sys_org_code, deleted, create_time` |

## 库区表 · `b_ware_zone` {#b-ware-zone}

同一仓库内的一个功能区域。

建立时选定保税属性与作业用途。改变用途前检查库存和未完任务，避免旧库存被错误分配。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `ware_zone_id` | `CHAR(32)` | 无 | 库区主键 |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](#b-warehouse) |
| `ware_zone_code` | `VARCHAR(50)` | `NULL` | 库区代码 |
| `ware_zone_name` | `VARCHAR(100)` | `NULL` | 库区名称 |
| `ware_zone_mode` | `VARCHAR(30)` | `NULL` | 库区属性代码 · [WareZoneModeEnum](./enums.md#ware-zone-mode) |
| `ware_zone_type` | `VARCHAR(30)` | `NULL` | 库区类型代码 · [WareZoneTypeEnum](./enums.md#ware-zone-type) |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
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
| 有效记录唯一 | `uk_warehouse_zone_code_deleted` | `warehouse_id, ware_zone_code, deleted` |
| 普通 | `idx_b_ware_zone_type` | `warehouse_id, ware_zone_type, deleted, enabled` |

## 库位表 · `b_ware_bin` {#b-ware-bin}

仓库中可扫码定位的一个存放位置。

归属库区和仓库必须一致。容量是物理上限，现存量来自库存余额，待上架量来自未执行计划，待拣量来自未拣占用。不得直接修改库位来调账。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `ware_bin_id` | `CHAR(32)` | 无 | 库位主键 |
| `warehouse_id` | `CHAR(32)` | `NULL` | 仓库主键 → [`b_warehouse`](#b-warehouse) |
| `ware_zone_id` | `CHAR(32)` | `NULL` | 库区主键 → [`b_ware_zone`](#b-ware-zone) |
| `ware_bin_code` | `VARCHAR(50)` | `NULL` | 库位代码 |
| `ware_bin_name` | `VARCHAR(100)` | `NULL` | 库位名称 |
| `ware_bin_barcode` | `VARCHAR(100)` | `NULL` | 库位条码 |
| `ware_bin_type` | `VARCHAR(30)` | `NULL` | 库位类型代码 · [WareBinTypeEnum](./enums.md#ware-bin-type) |
| `ware_bin_length` | `DECIMAL(18,6)` | `NULL` | 库位长度 |
| `ware_bin_width` | `DECIMAL(18,6)` | `NULL` | 库位宽度 |
| `ware_bin_height` | `DECIMAL(18,6)` | `NULL` | 库位高度 |
| `max_qty` | `DECIMAL(18,6)` | `NULL` | 最大数量 |
| `max_volume` | `DECIMAL(18,6)` | `NULL` | 最大体积 |
| `max_area` | `DECIMAL(18,6)` | `NULL` | 最大面积 |
| `max_weight` | `DECIMAL(18,6)` | `NULL` | 库位最大毛重 |
| `max_pallet_qty` | `DECIMAL(18,6)` | `NULL` | 最大托盘数量 |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](#b-unit).`unit_code` |
| `area_unit` | `CHAR(3)` | `NULL` | 面积单位 → [`b_unit`](#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](#b-unit).`unit_code` |
| `size_unit` | `CHAR(3)` | `NULL` | 尺寸单位 → [`b_unit`](#b-unit).`unit_code` |
| `ware_bin_row` | `INT` | `NULL` | 库位行 |
| `ware_bin_column` | `INT` | `NULL` | 库位列 |
| `ware_bin_layer` | `INT` | `NULL` | 库位层 |
| `pick_order` | `INT` | `NULL` | 拣货顺序 |
| `put_order` | `INT` | `NULL` | 上架顺序 |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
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
| 有效记录唯一 | `uk_warehouse_bin_code_deleted` | `warehouse_id, ware_bin_code, deleted` |
| 有效记录唯一 | `uk_warehouse_bin_barcode_deleted` | `warehouse_id, ware_bin_barcode, deleted` |
| 普通 | `idx_b_ware_bin_put` | `ware_zone_id, deleted, enabled, put_order` |
| 普通 | `idx_b_ware_bin_pick` | `ware_zone_id, deleted, enabled, pick_order` |

## 包装表 · `b_pack` {#b-pack}

一套主单位、内包装、外包装及托盘的换算定义。

每层记录直接折合主单位的数量。没有这一层时单位、系数同时为空。变更后新业务使用新比例，历史按行快照计算。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `pack_id` | `CHAR(32)` | 无 | 包装主键 |
| `pack_name` | `VARCHAR(100)` | `NULL` | 包装名称 |
| `main_unit` | `CHAR(3)` | `NULL` | 主单位 → [`b_unit`](#b-unit).`unit_code` |
| `inner_qty` | `DECIMAL(18,6)` | `NULL` | 每内包装折合主单位数量 |
| `inner_unit` | `CHAR(3)` | `NULL` | 内包装单位 → [`b_unit`](#b-unit).`unit_code` |
| `outer_qty` | `DECIMAL(18,6)` | `NULL` | 每外包装折合主单位数量 |
| `outer_unit` | `CHAR(3)` | `NULL` | 外包装单位 → [`b_unit`](#b-unit).`unit_code` |
| `pallet_qty` | `DECIMAL(18,6)` | `NULL` | 每托盘折合主单位数量 |
| `pallet_unit` | `CHAR(3)` | `NULL` | 托盘单位 → [`b_unit`](#b-unit).`unit_code` |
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
| 有效记录唯一 | `uk_pack_name_deleted` | `pack_name, deleted` |
| 普通 | `idx_b_pack_unit` | `main_unit, deleted` |

## 商品表 · `b_sku` {#b-sku}

委托人商品目录中的一个 SKU，可供多个货主共用。

使用委托人角色建档，主单位在有库存后锁定。默认包装必须属于该商品的有效包装。原产国和效期规则可随批次确认，改单不改历史来源。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `sku_id` | `CHAR(32)` | 无 | 商品主键 |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](#b-customer) |
| `sku_code` | `VARCHAR(100)` | `NULL` | 商品代码 |
| `customer_sku_code` | `VARCHAR(100)` | `NULL` | 客户商品代码 |
| `help_code` | `VARCHAR(255)` | `NULL` | 助记码 |
| `sku_name` | `VARCHAR(255)` | `NULL` | 商品名称 |
| `sku_name_en` | `VARCHAR(255)` | `NULL` | 商品英文名称 |
| `sku_spec` | `VARCHAR(255)` | `NULL` | 商品规格 |
| `sku_model` | `VARCHAR(255)` | `NULL` | 商品型号 |
| `gift` | `BIT(1)` | `NULL` | 是否赠品 |
| `country_code` | `CHAR(3)` | `NULL` | 默认原产国代码 → [`b_country`](#b-country).`country_code` |
| `hs_code` | `VARCHAR(20)` | `NULL` | HS编码 |
| `brand_name` | `VARCHAR(100)` | `NULL` | 品牌名称 |
| `customs_record_no` | `VARCHAR(100)` | `NULL` | 海关备案号 |
| `pack_id` | `CHAR(32)` | `NULL` | 默认包装主键 → [`b_pack`](#b-pack) |
| `sku_cost_type` | `VARCHAR(30)` | `NULL` | 商品计费分类标识 |
| `qty_unit` | `CHAR(3)` | `NULL` | 数量单位代码 → [`b_unit`](#b-unit).`unit_code` |
| `area_unit` | `CHAR(3)` | `NULL` | 面积单位 → [`b_unit`](#b-unit).`unit_code` |
| `volume_unit` | `CHAR(3)` | `NULL` | 体积单位代码 → [`b_unit`](#b-unit).`unit_code` |
| `size_unit` | `CHAR(3)` | `NULL` | 尺寸单位 → [`b_unit`](#b-unit).`unit_code` |
| `weight_unit` | `CHAR(3)` | `NULL` | 重量单位代码 → [`b_unit`](#b-unit).`unit_code` |
| `sku_length` | `DECIMAL(18,6)` | `NULL` | 商品长度 |
| `sku_width` | `DECIMAL(18,6)` | `NULL` | 商品宽度 |
| `sku_height` | `DECIMAL(18,6)` | `NULL` | 商品高度 |
| `converted_area` | `DECIMAL(18,6)` | `NULL` | 换算面积 |
| `converted_volume` | `DECIMAL(18,6)` | `NULL` | 换算体积 |
| `converted_net_weight` | `DECIMAL(18,6)` | `NULL` | 换算净重 |
| `converted_gross_weight` | `DECIMAL(18,6)` | `NULL` | 换算毛重 |
| `max_stock` | `DECIMAL(18,6)` | `NULL` | 最大库存数量 |
| `min_stock` | `DECIMAL(18,6)` | `NULL` | 最小库存数量 |
| `expiry_type` | `VARCHAR(30)` | `NULL` | 有效期类型代码 · [ExpiryTypeEnum](./enums.md#expiry-type) |
| `expiry_days` | `INT` | `NULL` | 有效期天数 |
| `expiry_warning_days` | `INT` | `NULL` | 有效期预警天数 |
| `sku_ext_json` | `JSON` | `NULL` | 商品扩展JSON |
| `sys_org_code` | `VARCHAR(50)` | `NULL` | 归属组织编码 → [`sys_org.sys_org_code`](../../admin/architecture/data-model.md) |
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
| 有效记录唯一 | `uk_entruster_sku_code_deleted` | `entruster_id, sku_code, deleted` |
| 普通 | `idx_b_sku_customer` | `entruster_id, customer_sku_code, deleted` |
| 普通 | `idx_b_sku_name` | `entruster_id, sku_name, deleted` |
| 普通 | `idx_b_sku_pack` | `pack_id, deleted` |
| 普通 | `idx_b_sku_org` | `sys_org_code, deleted, create_time` |

## 商品包装表 · `b_sku_pack` {#b-sku-pack}

一种商品可选用的一套包装。

按商品维护，主单位必须一致。创建商品时同时建立默认包装关联，停用前校验默认值和未完成任务。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `sku_pack_id` | `CHAR(32)` | 无 | 商品包装主键 |
| `sku_id` | `CHAR(32)` | `NULL` | 商品主键 → [`b_sku`](#b-sku) |
| `pack_id` | `CHAR(32)` | `NULL` | 包装主键 → [`b_pack`](#b-pack) |
| `pallet_desc` | `VARCHAR(255)` | `NULL` | 托盘描述 |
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
| 有效记录唯一 | `uk_sku_pack_deleted` | `sku_id, pack_id, deleted` |
| 普通 | `idx_b_sku_pack_pack` | `pack_id, deleted` |

## 商品条码表 · `b_sku_barcode` {#b-sku-barcode}

一个委托人下一条能唯一定位商品及包装层级的条码。

扫描按委托人精确匹配。主单位、内外包装和托盘都走同一个入口。校验包装归属及该层已配置，回显和历史单据保留原始条码。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `sku_barcode_id` | `CHAR(32)` | 无 | 商品条码主键 |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](#b-customer) |
| `sku_id` | `CHAR(32)` | `NULL` | 商品主键 → [`b_sku`](#b-sku) |
| `sku_pack_id` | `CHAR(32)` | `NULL` | 商品包装主键 → [`b_sku_pack`](#b-sku-pack) |
| `barcode` | `VARCHAR(100)` | `NULL` | 扫描条码 |
| `pack_level` | `VARCHAR(16)` | `NULL` | 对应包装层级 · [PackLevelEnum](./enums.md#pack-level) |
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
| 有效记录唯一 | `uk_entruster_barcode_deleted` | `entruster_id, barcode, deleted` |
| 普通 | `idx_b_sku_barcode_sku` | `sku_id, deleted` |
| 普通 | `idx_b_sku_barcode_pack` | `sku_pack_id, deleted` |

## 扩展字段配置表 · `b_ext_field_config` {#b-ext-field-config}

每个委托人在一个作用域内的一个 JSON 属性。

字段名区分大小写。首次被引用后锁定字段名、作用域、类型和选项编码。停用后历史 JSON 仍按既有含义读取，不能把旧键分配给新含义。

| 字段 | 类型 | 默认值 | 说明与关联 |
| --- | --- | --- | --- |
| `ext_field_config_id` | `CHAR(32)` | 无 | 扩展字段配置主键 |
| `entruster_id` | `CHAR(32)` | `NULL` | 委托人主键 → [`b_customer`](#b-customer) |
| `ext_scope` | `VARCHAR(20)` | `NULL` | 扩展字段作用域（商品 PRODUCT、入库 INBOUND、出库 OUTBOUND、明细 ITEM、装车 LOAD） · [ExtScopeEnum](./enums.md#ext-scope) |
| `field_name` | `VARCHAR(50)` | `NULL` | 扩展属性键 |
| `display_name` | `VARCHAR(100)` | `NULL` | 显示名称 |
| `data_type` | `VARCHAR(20)` | `NULL` | 数据类型 · [DataTypeEnum](./enums.md#data-type) |
| `control_type` | `VARCHAR(30)` | `NULL` | 控件类型 · [ExtControlEnum](./enums.md#ext-control) |
| `required` | `BIT(1)` | `NULL` | 是否必填 |
| `form_visible` | `BIT(1)` | `NULL` | 表单是否显示 |
| `detail_visible` | `BIT(1)` | `NULL` | 详情是否显示 |
| `query_visible` | `BIT(1)` | `NULL` | 查询是否显示 |
| `list_visible` | `BIT(1)` | `NULL` | 列表是否显示 |
| `options_json` | `JSON` | `NULL` | 下拉或单选选项 |
| `locked` | `BIT(1)` | `NULL` | 关键属性是否锁定 |
| `sort_no` | `INT` | `NULL` | 排序号 |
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
| 永久唯一 | `uk_ext_field` | `entruster_id, ext_scope, field_name` |
| 普通 | `idx_b_ext_field_config_scope` | `entruster_id, ext_scope, deleted, enabled, sort_no` |
