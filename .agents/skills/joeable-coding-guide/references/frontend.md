# ECWMS 前端

## 强制

### 页面与接口

- 先按[前端工作区边界](../../../../joeable-frontend-modules/joeable-admin-monorepo/AGENTS.md)确定落点。应用内业务目录与[后端接口](backend.md#接口和命名)的模块、对象两段对应，统一使用小写短横线命名。
- 以 `apps/ecwms/src/` 为根，在 `views/<模块>/<对象>/` 组织页面和交互组件。对应的 `api/<模块>/<对象>/index.ts` 集中定义接口基础路径，业务请求复用 `requestClient`。`model.ts` 定义查询、写入和响应类型。分页复用 `@vben/types` 的 `PageQuery`、`PageResult`，按请求客户端实际解包结果声明返回类型。
- 联动时核对 Controller、DTO、响应处理和权限配置。逐项对照 HTTP 方法、路径、参数位置、字段名与类型、缺省值、业务码和权限码。已有模板接口仅作参考，发现差异时明确受影响的调用方。

### 组件和交互

优先使用 Vben 组件和应用适配入口。通过配置、插槽和应用层组合满足业务差异。

| 场景 | 组件或类型 | 引入入口 |
| --- | --- | --- |
| 常规页面内容区顶层 | `Page` | `@vben/common-ui` |
| 模态框、抽屉 | `useVbenModal`、`useVbenDrawer` | `@vben/common-ui` |
| 表单 | `useVbenForm`、`VbenFormSchema`、`VbenFormProps` | `#/adapter/form` |
| 表格 | `useVbenVxeGrid`、`VxeTableGridOptions` | `#/adapter/vxe-table` |
| 详情、表格操作、独立裁剪 | `VbenDescriptions`、`VbenTableAction`、`VCropper` | `@vben/common-ui` |

组件注册、默认设置和渲染器由应用启动流程及适配层维护，页面只声明自己的表单和表格配置。表单内单图上传裁剪复用已注册的 `Upload`，按需设置 `crop`、`aspectRatio`。

### 路由和权限

- 应用在 `preferences.ts` 将 `app.accessMode` 默认设为 `mixed`。`coreRoutes` 承载根布局、登录等基础页面。本地入口用应用权限路由，后台授权的业务页面由菜单下发。同层同名路由合并时以后端字段为准。
- `WEBSITE` 页面菜单配置路由名、路径和组件。普通页面的 `component` 相对 `src/views/` 填写，以 `/` 开头并省略 `.vue`。布局组件使用应用注册的布局键。
- 以[资源权限](../../../../joeable-logical-modules/joeable-logical-admin/_document/sys-res.md#类型与授权)的 `sys_res.permission` 为准，命名遵循[功能权限码](backend.md#功能权限码)。菜单和按钮分别授权。
- 前端从权限码接口加载当前权限身份的权限码数组，结合菜单和接口结果控制显示。后端负责接口鉴权及数据范围。
- 多个页面需要共用同一权限判断时，才在应用适配层统一封装。

| 使用位置 | 判断方式 |
| --- | --- |
| 固定模板按钮 | `v-access:code="permissionCode"`，传入权限码字符串或数组，挂载时判断。 |
| 动态显示或组合条件 | `useAccess().hasAccessByCodes` 接收数组，任一权限码命中即通过。 |
| 表格操作项 | 配置 `auth` 时同时给 `VbenTableAction` 传入 `hasPermission`，将单个码转为数组后交给 `hasAccessByCodes`。 |

## 推荐

- 同一业务动作在工具栏和行操作中使用一致的中文名称。记录操作用「新增、修改、查看、删除」，检索用「查询、搜索、重置、刷新、重试」，表单用「保存、提交、确认、取消、关闭、返回」。
- 审批和状态操作用「审核、撤审、停用、启用」，文件操作用「导入、导出、下载、打印」。解除关联用「移除」，保留历史并使记录失效用「作废」，收回已发出的请求用「撤回」。服务运行控制用「启动、停止、重启」。

## 示例

- **目录**　`/rights/sys-user` 对应 `views/rights/sys-user/index.vue`、`api/rights/sys-user/index.ts` 和 `api/rights/sys-user/model.ts`。
- **菜单**　`/dashboard/analytics/index` 指向 `src/views/dashboard/analytics/index.vue`。
- **权限**　若只传 `auth`，表格操作仍可能显示。接入 `hasPermission` 后，用有权限和无权限的身份分别验证。
- **交互**　两个入口都打开同一个只读详情页时，均可用「查看」。需要区分影响范围时可用「批量审核」。
