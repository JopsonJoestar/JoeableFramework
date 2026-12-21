# 数据字典

数据字典将稳定的业务编码映射为可展示的名称、颜色和排序。应用判断业务条件时使用编码。调整显示名称不会改变已保存的业务值。

## 选择数据来源

- 枚举限定了可用值的场景使用内置字典，例如组织类型。后端提供默认选项，管理员可同步后调整展示。
- 由业务人员确定选项的场景使用自定义字典。先创建字典，再维护明细。

[建表脚本](../architecture/data-model.md#唯一性和删除)包含 `sys_dict` 和 `sys_dict_item`，无需预填选项。超管维护入口为 `/ops/sys-dict`。

下表列出 5 本基础字典和设计中心的报表数据类型字典。Website 还会发现同一应用中其他模块提供的字典，例如 [ECWMS 业务枚举](../../ecwms/database/enums.md)。

| 编码 | 枚举 | 默认明细编码 |
| --- | --- | --- |
| `SYS_DICT_COLOR` | [SysDictColorEnum](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/common/enums/SysDictColorEnum.java) | `blue`、`geekblue`、`cyan`、`green`、`lime`、`yellow`、`gold`、`orange`、`volcano`、`red`、`magenta`、`purple` |
| `SYS_ORG_TYPE` | `SysOrgTypeEnum` | `C`、`D` |
| `SYS_RES_TYPE` | `SysResTypeEnum` | `FOLDER`、`MENU`、`BUTTON` |
| `DATA_SCOPE` | [DataScopeEnum](../../framework/backend/data-scope/index.md) | `1`、`2`、`3`、`9` |
| `IMPORT_STATUS` | [ImportStatusEnum](../../framework/backend/core/json.md#业务枚举) | `CREATE`、`UPDATE`、`SKIP`、`CONFLICT`、`RESTRICTED` |
| `REPORT_DATA_TYPE` | `ReportDataTypeEnum` | `STRING`、`INTEGER`、`DECIMAL`、`BOOLEAN`、`DATE`、`DATETIME`、`STRING_ARRAY`、`DECIMAL_ARRAY` |

## 内置字典和自定义字典

- 字典主表的 `fixed` 表示是否内置，由服务端写入。枚举同步生成的内置字典为 `true`，管理员创建的自定义字典为 `false`。两类字典的编码在创建后均不可更改，明细继承所属字典的维护规则。
- 字典编码在未删除的字典中唯一，明细编码在同一字典的未删除明细中唯一。编码按字符串精确比较，保留大小写和前导零。名称由所有语言共用。
- 手工新增字典使用数据源默认隔离级别。`uk_sys_dict_code_deleted` 和 `uk_sys_dict_item_dict_code_deleted` 分别约束未删除的字典和明细。手工维护遇到相应编码冲突返回 `4102`。逻辑删除写入 `NULL`，允许编码重用。明细维护和字典删除保留跨表校验及事务保护。

## 枚举同步

首次接入 `IMPORT_STATUS` 时，未同步过资源导入字典的环境直接使用新定义。已同步的开发库需要先核对新编码是否被占用，再一次性修正原内置字典的编码、名称和明细顺序，最后同步补齐缺项。常规同步不会自动更名。新旧字典并存或有自定义字典占用新编码时，先核对归属，避免覆盖其他配置。

[SysDictEnumRegistry](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/basedata/facade/support/SysDictEnumRegistry.java) 在启动时扫描类路径下 `com.joeableframework` 中带 [@SysDict](../../framework/backend/core/json.md#业务枚举) 的枚举。扫描结果保存在只读集合中，供编码校验、选项查询和增量同步使用。启动和选项查询不写入数据库。部署新枚举定义后重启应用，再按需同步。

同步在一个 `SERIALIZABLE` 事务中补充缺失的主表和明细记录，已有记录的 ID、名称、颜色和排序保持不变。返回新增和跳过的字典数、明细数，以及枚举中不存在的定义 `removed`。移除的编码保留在库中，运行时不再作为内置选项返回。多个枚举占用同一字典编码、定义无效或自定义字典占用内置字典编码时，返回 `5104` 和冲突明细，整批不写入。代码定义重复或无效的字典不提供运行时选项，其他字典仍可读取。同步遇到锁竞争、字典或明细编码唯一索引冲突时，整批回滚并返回 `4109`，可刷新后再同步。

## 接口

所有接口使用 [Bearer 认证](../system/sys-login.md) 和 [Core 标准响应](../../framework/backend/core/index.md#标准响应)。仅选项接口向全部已登录用户开放，其余接口要求当前角色为 `001`。未登录返回 `4001`，无权管理返回 `4003`。

| 操作 | 请求 |
| --- | --- |
| 字典分页 | `GET /basedata/sys-dict/page`，必填 `page`、`pageSize`，可按 `keyword`、`sysDictCode`、`sysDictName`、`fixed`、`enabled` 筛选 |
| 字典明细 | `GET /basedata/sys-dict-item/list?sysDictId=...` |
| 创建字典 | `POST /basedata/sys-dict/create`，提交 `sysDictCode`、`sysDictName` 和可选展示字段 |
| 编辑字典 | `POST /basedata/sys-dict/update-by-id`，按 `sysDictId` 更新名称、排序和备注 |
| 启停字典 | `POST /basedata/sys-dict/enabled`，提交 `sysDictId` 和 `enabled` |
| 删除字典 | `POST /basedata/sys-dict/delete-by-id`，查询参数 `sysDictId` |
| 创建明细 | `POST /basedata/sys-dict-item/create`，提交 `sysDictId`、`sysDictItemCode`、`sysDictItemName` 及可选展示字段 |
| 编辑明细 | `POST /basedata/sys-dict-item/update-by-id`，按 `sysDictItemId` 保存编码、名称、排序、颜色和备注 |
| 启停明细 | `POST /basedata/sys-dict-item/enabled`，提交 `sysDictItemId` 和 `enabled` |
| 删除明细 | `POST /basedata/sys-dict-item/delete-by-id`，查询参数 `sysDictItemId` |
| 同步系统字典 | `POST /basedata/sys-dict/sync` |
| 批量获取展示选项 | `POST /basedata/sys-dict/options`，请求体为 `{"dictCodes":["SYS_ORG_TYPE","DATA_SCOPE"]}` |

### 写入限制

编码和名称必填，各最多 100 个字符，备注最多 500 个字符。新增时省略 `sortNo` 和 `enabled` 分别取 `0` 和 `true`，不能显式提交 `null`。编辑时提交排序号。创建和编辑成功返回主键，启停返回目标状态。

- 创建自定义字典时，不能占用枚举已登记或冲突的编码。修改字典编码返回 `4116`，删除前仍有明细返回 `4104`。
- 内置字典通过同步增加明细。禁止手工增删内置明细、改变内置编码、启停或删除内置项。对内置项执行受保护操作返回 `4107`。
- 自定义明细的编码可以修改。修改前应确认已有业务记录的编码引用，系统不会改写这些记录。

### 分页与明细

字典分页的 `keyword` 最多 100 个字符，省略或全空白时不限制结果。后端先按编码或名称包含关键字筛选，再按排序号和主键升序分页。`%` 和 `_` 按字面匹配。编码搜索忽略大小写，例如 `keyword=data` 能找到 `DATA_SCOPE`，不影响编码保存、唯一性校验和选项查询的精确匹配。同时传入多个筛选条件时取交集。

字典分页只查询 `sys_dict`，返回当前页的字典记录和符合筛选条件的字典总数。选中字典后，通过 `GET /basedata/sys-dict-item/list` 按 `sysDictId` 加载明细。

### 批量获取选项

`dictCodes` 至少包含一个非空白编码，每个编码最多 100 个字符。选项接口按字典编码返回数组。每项只包含 `code`、`label`、`color` 和 `enabled`。内置字典只返回当前枚举项，优先使用已保存的显示配置，缺失项使用默认值。自定义字典或明细停用时，对应选项仍可回显，但 `enabled` 为 `false`。未知字典返回空数组。字典选项只供展示，授权、数据范围和层级校验仍由业务接口决定。见[字典数据源与组件](#字典数据源与组件)。

管理接口与 `sys_dict_item.sys_dict_item_code` 一律使用文本键，最多 100 个字符。内置选项按该键匹配保存的名称、颜色和排序，`code` 取自枚举本身。数字状态在同步前后均返回 JSON 数字，例如 `LOCOUT_STATUS` 的 `70`。字符串枚举和自定义字典保留原始文本，例如 `DATA_SCOPE` 的 `"1"` 和自定义编码 `"001"`。调用方按原类型匹配选项。

## 标签颜色

`color` 可为 `null`（默认样式）、`SysDictColorEnum` 的小写编码或六位十六进制颜色（如 `#1677FF`、`#ff6600`）。清除时提交 `null`。自定义色只保存在当前明细，不会新增系统颜色。新增和修改共用校验，未知编码、空串、短色值和含透明度的颜色返回 `4000`，错误字段为 `color`。

`SYS_DICT_COLOR` 使用明细编码作为自身颜色值。管理员可维护名称、排序和备注，保存时须原样保留编码和颜色，改码或改色返回 `4107`。颜色选项沿用下方的批量查询和增量同步规则。新增内置色时扩展枚举，使用标签组件支持的预设编码。

- 字典明细编辑器按需通过 `useJoeDict(SysDictCode.SYS_DICT_COLOR)` 加载内置颜色，名称和排序来自后端，失败可重试。普通业务标签直接使用各自的 `color`，无需另查调色板。
- 选择内置标签，或用取色器、手填 `#RRGGBB` 配置当前明细。点击「默认」或「清除」保存为 `null`。自定义色只影响当前明细。内置字典「字典颜色」的明细只能修改名称、排序和备注。

## 字典数据源与组件

应用在 [bootstrap.ts](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/src/bootstrap.ts) 调用 [`createSysDictSource(getSysDictOptions)`](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/src/services/sys-dict-source.ts) 创建字典数据源，并通过 `joeDictKey` 注入。同一轮渲染按需合并请求，在当前登录会话内复用结果。字典维护后刷新对应选项，切换身份和登出时清空缓存。其他会话可刷新页面获取新值。

页面组件和表单示例见 [Joeable UI 的字典和列表](../../framework/frontend/components/joeable.md#字典和列表)。

验证同步时，先调整一个内置选项的名称，再连续同步两次。已有名称和主键应保持不变，缺失的明细只补充一次。切换身份后重新打开页面，确认使用新会话加载选项。
