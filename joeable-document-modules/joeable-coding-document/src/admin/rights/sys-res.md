# 资源管理

一个页面通常由一个菜单和若干操作按钮组成。例如在网页后台的「权限管理」目录下注册「用户管理」菜单，再在该菜单下注册「新增用户」按钮。菜单决定页面入口，按钮可单独授予角色。

## 类型与授权

`SysResTypeEnum` 的编码用于 `sys_res_type` 和接口字段 `sysResType`。

| 类型 | 用途与必填配置 |
| --- | --- |
| `FOLDER` | 目录，可挂下级目录和菜单 |
| `MENU` | 页面，必填路由名称和路径。`SYS_RES_WEB_TREE` 菜单还须填写组件 |
| `BUTTON` | 菜单下的操作，必填权限码 |

- 菜单可配置页面访问权限码。后端 `@HasPermission`、资源 `permission` 和前端使用相同的四段式权限码，例如 `Admin:Rights:SysUser:Create`。菜单和按钮分别授权。 [权限码命名](https://github.com/JopsonJoestar/JoeableFramework/blob/main/.agents/skills/joeable-coding-guide/references/backend.md#功能权限码) · [Joeable 鉴权](../../framework/backend/security/index.md)
- 应用校验资源名称、类型和各类型的必填字段。`route_name` 使用 `utf8mb4_0900_bin` 精确比较。普通维护按应用 ID 与路由名称查重，编辑时排除自身。`uk_sys_res_app_route_name_deleted (sys_app_id, route_name, deleted)` 保证同一应用未删除的非空路由名称唯一，停用仍占用，逻辑删除后可复用。普通维护发生重名时返回 `4102`。
- 同一 Website 的所有资源树共用 `uk_sys_res_permission_deleted (permission, deleted)`。停用资源仍占用权限码，逻辑删除后可在新增、编辑及导入时重新使用。无权限码的目录和菜单存 `NULL`。
- 停用目录或菜单后，其子树停止参与导航组装和权限加载。子节点自身的启用状态保持不变，重新启用上级后按各节点自身的状态生效。

## 资源树与层级

每个 Website 独立维护资源。同一个 Website 的网页后台和手持终端共用 `sys_res`，各自从对应的根标识开始组树。

| 枚举项及资源树编码 | 显示名称 | `sys_app_id` 和首层 `parent_id` |
| --- | --- | --- |
| `SYS_RES_WEB_TREE` | 网页后台 | `a646e3036b9122ee181830b8b49825f8` |
| `SYS_RES_PDA_TREE` | 手持终端 | `449b0aa8ad0df48b1c901ca75aa0ddf0` |

- `treeCode` 在查询参数和 JSON 中均按编码精确匹配。未知编码返回 `4000`。资源管理与角色授权共用[资源树选项](./sys-role-auth.md#授权抽屉)。
- `SysResTreeEnum.getCode()` 提供资源树编码，`getLabel()` 提供显示名称。`getId()` 返回编码的 UTF-8 MD5，使用 32 字符的小写十六进制表示。编码投入使用后固定，新增资源树时增加枚举项。 [资源树枚举](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/common/enums/SysResTreeEnum.java)
- 所有层级的 `sys_app_id` 均由服务端根据 `treeCode` 填写，等于接口返回的 `rootId`，创建后固定。首层 `parent_id` 等于 `sys_app_id`，下级 `parent_id` 指向同应用父资源的 `sys_res_id`。
- 资源管理、角色授权和导入共用 `listByRootId`，按 `sys_app_id`、`deleted = 0` 查询，按 `sort_no` 和 `sys_res_id` 升序排列。管理树和授权树从对应根标识按父子关系组装，只返回根可达的节点，分别保留各自的返回字段。

### 移动节点

编辑时先核对原资源的应用归属。挂到资源下时通过 `listSelfAndParentBySysResId` 核对目标父级及其完整父链，要求同应用且能到达该应用根标识。移动到首层时，目标父级直接取根标识。应用拒绝跨树挂载，以及挂到自身或下级形成循环。目录和菜单可以位于首层，按钮须挂在菜单下。

## 维护接口

ECWMS 的「超管运维 → 资源管理」使用[前端静态权限路由](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/router/routes/static/ops.ts)。当前登录角色必须是 `001`。两级入口无需录入资源表，初始化管理员可直接维护首个目录。

[资源管理接口](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/controller/SysResController.java)统一使用 `/rights/sys-res` 前缀和 [Bearer 认证](../system/sys-login.md)。标准响应均为 HTTP `200`，未登录返回业务码 `4001`，普通角色返回 `4003`，即使有同名权限码也不能调用。

| 请求 | 参数与结果 |
| --- | --- |
| `GET /rights/sys-res/tree` | 传入[资源树编码](#资源树与层级)，例如 `treeCode=SYS_RES_WEB_TREE`。返回 `rootId` 和 `children`，含全部未删除的可达目录、菜单和按钮，保留停用节点和空目录。管理节点另含 `component`、`routeMeta` 和 `updateTime`。 |
| `GET /rights/sys-res/get-by-id` | 查询参数 `sysResId`。返回资源配置、备注、`createTime` 和 `updateTime`。 |
| `POST /rights/sys-res/create` | JSON 提交树编码、父级、名称、类型和相应配置。省略 `sortNo`、`enabled` 时分别取 0、true，显式传 `null` 校验失败。返回资源 ID。 |
| `POST /rights/sys-res/update-by-id` | JSON 提交资源 ID 和完整编辑字段。调整 `parentId` 移动资源，调整 `sortNo` 排序。 |
| `POST /rights/sys-res/enabled` | JSON 提交 `sysResId` 和 `enabled`，仅修改当前节点。 |
| `POST /rights/sys-res/delete-by-id` | 查询参数 `sysResId`。仅允许逻辑删除无下级且没有角色授权的资源。 |

管理树和详情只查询 `sys_res`。授权状态由[角色授权树](./sys-role-auth.md#授权抽屉)提供。

- 资源名称旁和详情中的图标来自 `routeMeta.icon`，没有配置时留空。关键词可匹配名称、路由名称、路由路径、组件和权限码，命中下级时保留祖先。列表中的“上级已停用”不改变本节点的启用值。
- 首层资源的父级使用接口返回的 `rootId`。同级按排序号、资源 ID 升序展示。修改时资源类型固定，修改权限码或删除资源时，由服务端在事务中校验授权依赖。存在授权时返回 `4104`，须先撤销授权。
- 管理页面只编辑 `routeMeta` 中的图标、隐藏菜单和页面缓存设置，保留其他展示属性。保存后重新加载当前登录上下文。其他会话的导航按[登录上下文约定](../system/sys-login.md#登录上下文)刷新。

### 字段校验

资源名称、路由名称和权限码各最多 100 个字符，路由路径、组件和备注各最多 500 个字符。权限码采用四段式大驼峰格式。更新时同时提交 `treeCode`、`sysResId`、`parentId`、`sysResType`、`sysResName`、`sortNo`、`enabled` 和类型要求的配置。

### 网页保留路由

网页后台的目录和菜单不得占用以下入口。路由名称按原文精确匹配，路径按拼接后的完整路径比较，忽略大小写。手持终端资源树不受此限制。

| 入口 | 保留名称 | 保留路径 |
| --- | --- | --- |
| 根布局 | `Root` | `/` |
| 登录认证 | `Authentication`、`Login` | `/auth` 及其子路径 |
| 工作台 | `Dashboard`、`Workspace` | `/dashboard`、`/dashboard/workspace` |
| 个人中心 | `Profile` | `/system/profile` |
| 异常兜底 | `FallbackNotFound` | 仅保留名称 |
| 报表预览 | `ReportPreview` | `/designer/report-preview` |
| 超管运维 | `SuperAdminOps`、`SysRes`、`SysDict` | `/ops` 及其子路径 |

网页菜单也不能使用资源管理和[字典管理](../basedata/sys-dict.md)的专用组件。

绝对路径从根开始，其他路径接在父目录下。父目录为 `/system` 时，子项 `profile` 会占用个人中心，`profile-list` 可以使用。校验不改写保存的路径。移动目录或修改目录路径时，服务端也检查相对路径子项是否会占用保留入口。

### 冲突与事务

- 新增、修改和删除在 `SERIALIZABLE` 事务内校验层级、业务键或删除依赖。启停沿用默认隔离级别。资源或上级不存在、删除未命中返回 `4004`。版本冲突返回 `4103`，数据库锁竞争返回 `4109`。
- 路由名或权限码重复返回 `4102`，占用网页保留入口返回 `4107`。修改资源类型返回 `4116`，授权阻止修改权限码或存在删除依赖返回 `4104`。
- 跨树移动或父子类型不匹配返回 `4110`，移动到自身或下级返回 `4111`。新增写入零行返回 `5101`。

## JSON 导入

用一个请求导入同一资源树下的多份配置。客户端按选择顺序合并各文件的 `children`，服务端以整个请求为单位校验和写入。配置文件位置及选择方式见 [ECWMS 内置资源](../../ecwms/development/resources.md)。

向 `POST /rights/sys-res/import` 提交 `treeCode` 和非空的 `children`。节点使用新增资源的业务字段，下级继续放在 `children` 中。前端核对每份配置的树编码和根节点，后端按嵌套关系分配新主键和父级。配置中只维护资源信息，账号、凭据、授权关系、审计和版本都不属于导入字段。

### 怎样判断资源已存在

先确定父级，再在同级中查找目录、菜单的 `routeName` 或按钮的 `permission`。已有节点还须符合类型与权限码要求。新目录下的子项不会匹配到根下的同名项。已有同名目录缺少路由名称时，先在资源管理中补齐稳定的名称。

路由名称按原文精确比较，`SysUser` 与 `sysuser`、`Cafe` 与 `Café` 都是不同名称。同一应用中不同父级不能使用完全相同的路由名，跨应用可以重名。

资源导入的 `items[].action` 使用 Core 的 [ImportStatusEnum](../../framework/backend/core/json.md#业务枚举)，仅返回以下三项。资源页面从 `IMPORT_STATUS` 字典读取名称与颜色。

| 结果 | 对业务数据的影响 |
| --- | --- |
| `CREATE` | 新建节点，可在已有菜单下增补按钮。重新导入已删除的资源时生成新主键，需重新授权 |
| `SKIP` | 保留原值、主键和授权，仅展示字段差异。配置中没有列出的节点也会保留 |
| `CONFLICT` | 报告冲突路径与原因，整批取消。不同文件中的冲突与单文件内的冲突按相同规则处理 |

### 冲突处理

响应包括 `created`、`skipped`、`conflicts` 和 `items`。全部跳过仍返回 `0`。以下情况返回 `4124`，新增和跳过数均为零，`data.items` 只列出冲突。

- 配置中的节点类型、字段或层级无效，或使用了[网页保留路由](#网页保留路由)。已有目录按数据库中保留的路径解析相对子项，新目录按导入路径解析。
- 路由名称在应用内重复，或权限码与其他未删除的资源冲突。
- 并发导入命中路由名或权限码唯一索引。

校验与按父子顺序写入处于同一个 `SERIALIZABLE` 事务。即使前面的节点已经写入，后续冲突也会回滚全部变更。写入零行返回 `5101`。

### 批量校验

普通新增、编辑和导入共用 [SysResValidator](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/validation/SysResValidator.java) 的字段和保留路由校验。普通维护逐项查重，导入按批次检查待新增的权限码。[SysResConvert](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/convert/SysResConvert.java) 只合并本页面维护的路由展示属性，保留其他配置。导入遇到已有节点时只展示差异，不覆盖原配置。

`SysResFacade.doImport` 在事务内调用 [SysResImportPlanner](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/importer/SysResImportPlanner.java)。每次请求调用一次 `listByRootId`，读取当前应用未删除的资源，建立路由名称及同级节点索引。命中已有节点时直接比较已读字段，无需再次读取详情。仅待新增的权限码需要跨应用查询，每批最多 1000 个。出现冲突时按文件顺序返回明细。全部通过后由 Facade 按父子顺序写入，每个节点的 `sys_app_id` 均取自本次导入的 `treeCode`。

## 网页导航

[登录上下文](../system/sys-login.md#登录上下文) 只返回从 `SYS_RES_WEB_TREE` 根标识可达的有效网页菜单。普通角色按[明确授权](./sys-role-auth.md#资源生效)取得菜单，管理员取得全部有效菜单。逐级补齐父目录，不显示空目录、按钮和手持终端资源。同级按 `sort_no`、`sys_res_id` 升序排列。菜单可不填权限码，仅授权按钮不会使所属菜单出现在导航中。

每个节点包含 `sysResId`、`sysResName`、`sysResType`、`routeName`、`routePath`、`component`、`routeMeta` 和 `children`。叶节点的 `children` 为空数组。

页面组件的解析、图标和保留入口见[动态菜单与内置资源](../../ecwms/development/resources.md)。
