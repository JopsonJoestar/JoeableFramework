# 系统资源树业务规则

表结构见 [Admin 建表 SQL](../_database/joeable-admin-schema.sql)。

## 资源管理

ECWMS 的「超管运维 → 资源管理」使用[前端静态权限路由](../../../joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/router/routes/static/ops.ts)。当前登录角色必须是 `ADMINISTRATOR`。两级入口无需录入资源表，空库也能通过已预置的超级管理员维护首个目录。网页动态菜单不得占用 `SuperAdminOps`、`SysRes`、`SysDict`、`/ops` 及其子路径，或复用资源管理和[字典管理](sys-dict.md)的页面组件。

[资源管理接口](../src/main/java/com/joeableframework/admin/modules/rights/controller/SysResController.java)统一使用 `/rights/sys-res` 前缀和 [Bearer 认证](sys-login.md)。标准响应均为 HTTP `200`，未登录返回业务码 `4001`，普通角色返回 `4003`，即使有同名权限码也不能调用。

| 请求 | 参数与结果 |
| --- | --- |
| `GET /tree` | 传入[资源树编码](#资源树与层级)，例如 `treeCode=SYS_RES_WEB_TREE`。返回 `rootId` 和 `children`，含全部未删除的可达目录、菜单和按钮，保留停用节点和空目录。 |
| `GET /get-by-id` | 查询参数 `sysResId`。详情中的 `granted` 表示存在尚未撤销的角色授权。 |
| `POST /create` | JSON 提交树编码、父级、名称、类型和相应配置。省略 `sortNo`、`enabled` 时分别取 0、true，显式传 `null` 校验失败。返回资源 ID。 |
| `POST /update-by-id` | JSON 提交资源 ID 和完整编辑字段。调整 `parentId` 移动资源，调整 `sortNo` 排序。 |
| `POST /enabled` | JSON 提交 `sysResId` 和 `enabled`，仅修改当前节点。 |
| `POST /delete-by-id` | 查询参数 `sysResId`。仅允许逻辑删除无下级且没有角色授权的资源。 |

- 首层资源的父级使用接口返回的 `rootId`。同级按排序号、资源 ID 升序展示。修改时资源类型固定，变更已授权资源的权限码前须先撤销授权。
- 管理页面只编辑 `routeMeta` 中的图标、隐藏菜单和页面缓存设置，保留其他展示属性。保存后重新加载当前登录上下文。其他会话的导航按[登录上下文约定](sys-login.md#登录上下文)刷新。
- 新增、修改和删除在 `SERIALIZABLE` 事务内校验层级、业务键或删除依赖。启停沿用默认隔离级别。资源或上级不存在、删除未命中返回 `4004`。版本冲突返回 `4103`，数据库锁竞争返回 `4109`。
- 路由名或权限码重复返回 `4102`，占用超管静态入口返回 `4107`。修改资源类型返回 `4116`，授权阻止修改权限码或存在删除依赖返回 `4104`。
- 跨树移动或父子类型不匹配返回 `4110`，移动到自身或下级返回 `4111`。新增写入零行返回 `5101`。

## JSON 导入

超级管理员在「超管运维 → 资源管理」选定网页后台或手持终端后，点击「导入 JSON」。可选择当前树的内置配置或本地 `.json` 文件（最多 2 MB）。选择配置不发送请求。点击「导入」后查看处理明细，关闭成功结果后刷新资源树和当前登录上下文。网络中断导致结果未确认时，先刷新资源树核对，不自动重试。

- `POST /rights/sys-res/import` 接收 `treeCode` 和非空 `children`。节点使用新增资源的业务字段，由嵌套的 `children` 表示下级。文件指定树编码，服务端根据层级设置父级并为新增节点分配主键。节点类型或字段不合法时，结果中给出对应路径和原因。禁止在配置中维护账号、凭据、授权关系、审计或版本数据。
- 导入的目录和菜单在所属树中按 `routeName` 定位，按钮按全局 `permission` 定位。已有节点须与原父级、类型及权限码一致。如果同级已有同名无路由名称目录，请先在资源管理中补齐稳定的路由名称。
- 返回 `created`、`skipped`、`conflicts` 和处理明细 `items`。成功时业务码为 `0`，按实际写入和跳过的数量统计，明细标记 `CREATE` 或 `SKIP`。全部跳过也视为成功。已有节点展示字段差异并保留原值、主键和授权。不会删除文件未列出的资源。新增按钮可挂在已存在的菜单下。
- 文件内路由名称由 MySQL 批量按资源表的 `utf8mb4_0900_ai_ci` 排序规则查重，保留原值。`SysUser` 与 `sysuser`、`Cafe` 与 `Café` 分别视为同名。库内只检查同一棵树的未删除路由名称。
- 校验和按父子顺序写入在同一 `SERIALIZABLE` 事务内完成。文件内重复、跨父级冲突、已删除资源占用的权限码、保留路由和非法层级都会阻止导入。配置冲突返回 `4124` 和 `data.items` 冲突明细，整批零写入，新增和跳过均为零，明细仅列出 `CONFLICT` 路径和原因。写入零行时抛出业务异常并返回 `5101`。写入失败时整体回滚。

ECWMS 的 [权限管理配置](../../../joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/resources/rights.json) 定义目录、菜单及操作。详见 [ECWMS 接入说明](../../../joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/README.md)。

## 资源树与层级

每个 Website 独立维护资源。同一个 Website 的网页后台和手持终端共用 `sys_res`，各自从对应的根标识开始组树。

| 枚举项 | 资源树编码 | 显示名称 | 首层资源的 `parent_id` |
| --- | --- | --- | --- |
| `SYS_RES_WEB_ROOT` | `SYS_RES_WEB_TREE` | 网页后台 | `a646e3036b9122ee181830b8b49825f8` |
| `SYS_RES_PDA_ROOT` | `SYS_RES_PDA_TREE` | 手持终端 | `449b0aa8ad0df48b1c901ca75aa0ddf0` |

- `treeCode` 在查询参数和 JSON 中均按编码精确匹配。未知编码返回 `4000`。资源管理与角色授权共用[资源树选项](sys-role-auth.md#授权抽屉)。
- `SysResTreeEnum.getCode()` 提供资源树编码，`getLabel()` 提供显示名称。`getId()` 返回编码的 UTF-8 MD5，使用 32 字符的小写十六进制表示。编码投入使用后固定，新增资源树时增加枚举项。 [资源树枚举](../src/main/java/com/joeableframework/admin/common/enums/SysResTreeEnum.java)
- 首层资源的 `parent_id` 填所属树的根标识。子资源的 `parent_id` 填同树父资源的 `sys_res_id`。根标识保留给首层资源作为父级标识。
- 组树时用根标识匹配 `parent_id` 取首层，再按父子关系逐级展开。查询单条资源时，沿父链回溯到根标识确定所属树。
- 移动资源时比较原资源和目标父级的根标识。移动到首层时，目标父级直接取根标识。应用拒绝跨树挂载，以及挂到自身或下级形成循环。目录和菜单可以位于首层，按钮须挂在菜单下。

## 组树示例

- `SYS_RES_WEB_ROOT.getId()` → 系统管理（目录） → 用户管理（菜单） → 新增用户（按钮）。
- `SYS_RES_PDA_ROOT.getId()` → 库存管理（目录） → 库存查询（菜单） → 扫码查询（按钮）。

## 类型与授权

`SysResTypeEnum` 的编码用于 `sys_res_type` 和接口字段 `sysResType`。

| 类型 | 用途与必填配置 |
| --- | --- |
| `FOLDER` | 目录，可挂下级目录和菜单 |
| `MENU` | 页面，必填路由名称和路径。`SYS_RES_WEB_ROOT` 菜单还须填写组件 |
| `BUTTON` | 菜单下的操作，必填权限码 |

- 菜单可配置页面访问权限码。后端 `@HasPermission`、资源 `permission` 和前端使用相同的四段式权限码，例如 `Admin:Rights:SysUser:Create`。菜单和按钮分别授权。 [权限码命名](../../../.agents/skills/joeable-coding-guide/references/backend.md#功能权限码) · [Joeable 鉴权](../../../joeable-starter-modules/_document/security.md)
- 应用校验资源名称、类型和各类型的必填字段。路由名称在同树的未删除资源中唯一。查重时按路由名称查询未删除的候选资源，再沿父链比较根标识。
- 权限码在同一 Website 的所有资源树中查重，包含已删除记录。路由名称和权限码的查重与写入均按业务键串行，直至事务提交。
- 停用目录或菜单后，其子树停止参与导航组装和权限加载。子节点自身的启用状态保持不变，重新启用上级后按各节点原有状态生效。

## 网页导航

[登录上下文](sys-login.md#登录上下文) 只返回从 `SYS_RES_WEB_ROOT` 根标识可达的有效网页菜单。普通角色按[明确授权](sys-role-auth.md#资源生效)取得菜单，管理员取得全部有效菜单。逐级补齐父目录，不显示空目录、按钮和手持终端资源。同级按 `sort_no`、`sys_res_id` 升序排列。菜单可不填权限码，仅授权按钮不会使所属菜单出现在导航中。

每个节点包含 `sysResId`、`sysResName`、`sysResType`、`routeName`、`routePath`、`component`、`routeMeta` 和 `children`。叶节点的 `children` 为空数组。

- 目录缺少名称或路径时，前端用资源 ID 生成路由标识和路径。页面组件以 `/` 开头，相对应用的 `src/views`，省略 `.vue`。
- ECWMS 只加载已注册的业务视图，保留登录、根布局和工作台入口。展示配置只取 `icon`、`hideInMenu` 和 `keepAlive`，标题取资源名称。未部署对应组件的菜单不注册。
