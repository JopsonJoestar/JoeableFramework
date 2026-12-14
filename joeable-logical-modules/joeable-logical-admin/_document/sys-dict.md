# 数据字典

## 初始化

部署前在 Admin 数据库中准备 [sys_dict 和 sys_dict_item](../_database/joeable-admin-schema.sql)。新库执行完整建表脚本，已有库只执行缺少的两条建表语句。部署方无需预置字典数据。

使用 `ADMINISTRATOR` 身份登录 ECWMS，进入「超管运维 → 字典管理」，点击「同步系统字典」。入口是静态路由 `/ops/sys-dict`，无需导入菜单资源。同步前，业务页面已经可以使用当前枚举的默认选项。同步后，管理员可以修改显示配置。

| 编码 | 枚举 | 默认明细编码 |
| --- | --- | --- |
| `SYS_ORG_TYPE` | `SysOrgTypeEnum` | `C`、`D` |
| `SYS_RES_TYPE` | `SysResTypeEnum` | `FOLDER`、`MENU`、`BUTTON` |
| `DATA_SCOPE` | [DataScopeEnum](../../../joeable-starter-modules/_document/datascope.md) | `1`、`2`、`3`、`9` |
| `SYS_RES_IMPORT_ACTION` | `SysResImportActionEnum` | `CREATE`、`SKIP`、`CONFLICT` |

## 固定字典和手工字典

- 字典主表的 `fixed` 由服务端写入。固定字典来自枚举，手工字典来自管理界面。明细继承主表的维护规则。字典编码均不可更改。
- 固定字典和明细允许调整名称、排序和备注，明细还可修改颜色。不能手工增删明细、修改明细编码、启停或删除固定字典和明细。
- 手工字典及明细可以启停和逻辑删除。删除字典前须先删除全部未删除明细，包括已停用的明细。
- 手工明细直接修改原记录。例如将 `01` 改为 `02` 后，历史业务表仍保存 `01`，页面找不到选项时显示原编码。重新使用 `01` 后，旧记录会显示新名称。
- 字典编码在未删除的字典中唯一，明细编码在同一字典的未删除明细中唯一。编码按字符串精确比较，保留大小写和前导零。名称由所有语言共用。颜色可为空或取 `blue`、`cyan`、`green`、`orange`、`red`、`purple`。

## 枚举同步

[SysDictEnumRegistry](../src/main/java/com/joeableframework/admin/modules/basedata/dict/SysDictEnumRegistry.java) 在启动时扫描类路径下 `com.joeableframework` 中带 [@SysDict](../../../joeable-starter-modules/_document/core.md#业务枚举) 的枚举。启动和选项查询不写入数据库。部署新枚举定义后重启应用，再按需同步。

同步在一个 `SERIALIZABLE` 事务中补充缺失的主表和明细记录，已有记录的 ID、名称、颜色和排序保持不变。返回新增和跳过的字典数、明细数，以及代码已移除的定义 `removed`。移除的编码保留在库中，运行时不再作为固定选项返回。多个枚举占用同一字典编码、定义无效或手工字典占用系统编码时，返回 `5104` 和冲突明细，整批不写入。代码定义重复或无效的字典不提供运行时选项，其他字典仍可读取。并发锁竞争返回 `4109`，可刷新后再同步。

## 接口

所有接口使用 [Bearer 认证](sys-login.md) 和 [Core 标准响应](../../../joeable-starter-modules/_document/core.md#标准响应)。仅选项接口向全部已登录用户开放，其余接口要求当前角色为 `ADMINISTRATOR`。未登录返回 `4001`，无权管理返回 `4003`。

| 操作 | 请求 |
| --- | --- |
| 字典分页 | `GET /basedata/sys-dict/page`，必填 `page`、`pageSize`，可按 `sysDictCode`、`sysDictName`、`fixed`、`enabled` 筛选 |
| 字典明细 | `GET /basedata/sys-dict-item/list?sysDictId=...` |
| 字典维护 | `POST /basedata/sys-dict/` 下的 `create`、`update-by-id`、`enabled`、`delete-by-id?sysDictId=...` |
| 明细维护 | `POST /basedata/sys-dict-item/` 下的 `create`、`update-by-id`、`enabled`、`delete-by-id?sysDictItemId=...` |
| 同步系统字典 | `POST /basedata/sys-dict/sync` |
| 批量获取展示选项 | `POST /basedata/sys-dict/options`，请求体为 `{"dictCodes":["SYS_ORG_TYPE","DATA_SCOPE"]}` |

选项接口按字典编码返回数组。每项只包含 `code`、`label`、`color` 和 `enabled`。固定字典只返回当前枚举项，优先使用已保存的显示配置，缺失项使用默认值。手工字典或明细停用时，对应选项仍可回显，但 `enabled` 为 `false`。未知字典返回空数组。字典选项只供展示，授权、数据范围和层级校验仍由业务接口决定。见 [ECWMS 字典组件](../../../joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/README.md#数据字典)。
