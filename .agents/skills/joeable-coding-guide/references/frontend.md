# 前端编码规范

适用于页面、组件、样式和前端构建。

## 【强制】

### 优先使用 Vben 组件

新增或修改以下场景时，必须优先使用对应的 Vben 组件及项目已有的适配入口。

| 场景 | 组件或方法 | 引入路径 |
| --- | --- | --- |
| 常规业务页面 | `Page` | `@vben/common-ui` |
| 模态框 | `useVbenModal` | `@vben/common-ui` |
| 抽屉 | `useVbenDrawer` | `@vben/common-ui` |
| 表单 | `useVbenForm` | `#/adapter/form` |
| 数据表格 | `useVbenVxeGrid` | `#/adapter/vxe-table` |
| 只读详情和描述列表 | `VbenDescriptions` | `@vben/common-ui` |
| 表格操作列 | `VbenTableAction` | `@vben/common-ui` |
| 图片裁剪 | `VCropper` | `@vben/common-ui` |

常规页面以 `Page` 作为内容区顶层容器，复杂布局在其基础上组合。业务差异优先通过组件配置、插槽和应用层组合实现。确有能力缺口时，在应用层补充，涉及受保护目录的调整遵循前端 `AGENTS.md`。

#### 业务页面引入

在 `apps/ecwms/` 内按页面所需选择以下入口。

```ts
import {
  Page,
  useVbenDrawer,
  useVbenModal,
  VbenDescriptions,
  VbenTableAction,
  VCropper,
} from '@vben/common-ui';

import { useVbenForm } from '#/adapter/form';
import { useVbenVxeGrid } from '#/adapter/vxe-table';
```

- **表单和表格走应用适配层。** `VbenFormSchema`、`VbenFormProps` 等表单类型也从 `#/adapter/form` 引入，`VxeTableGridOptions` 等表格类型从 `#/adapter/vxe-table` 引入。组件注册和表单配置由启动流程完成，表格默认配置和渲染器由表格适配器统一设置，页面只声明自身的表单和表格配置。
- **表格操作列接入权限判断。** ECWMS 当前从 `@vben/common-ui` 引入 `VbenTableAction`。配置操作项的 `auth` 时，须通过 `hasPermission` 接入应用的权限码判断。官方 Playground 在自己的表格适配器中统一注入了这个回调，因此它的页面从 `#/adapter/vxe-table` 引入 `VbenTableAction`。ECWMS 多个页面需要共用同一权限规则时，再在应用适配层统一封装。
- **裁剪按使用场景接入。** 独立裁剪界面使用 `VCropper`。表单中的单图上传裁剪使用 ECWMS 已注册的 `Upload`，按需启用 `crop` 和设置 `aspectRatio`。

### 前端权限使用

#### 路由与业务菜单

- **默认采用 `mixed`。** 接入时在应用 `preferences.ts` 中设置 `app.accessMode` 为 `mixed`。本地权限路由和后端菜单并行生成，同层同名路由合并时以后台字段为准。
- `coreRoutes` 用于根布局、登录等框架基础页面。由后台授权的业务页通过后台菜单下发，前端维护的入口通过应用本地权限路由注册。
- `WEBSITE` 页面菜单填写路由名、路由路径和组件路径。普通页面的 `component` 使用 `src/views/` 下的相对路径，以 `/` 开头并省略 `.vue`。例如 `/dashboard/analytics/index` 对应 `src/views/dashboard/analytics/index.vue`。布局型组件使用应用注册的布局键。

#### 权限码与操作显示

以后台 `sys_res.permission` 为准，前端判断与接口鉴权使用相同权限码，包括大小写。菜单和按钮分别授权，前端从权限码接口加载当前权限身份的权限码数组。

| 入口 | 使用规则 |
| --- | --- |
| 固定模板按钮 | 使用 `v-access:code="permissionCode"`，传入有效的权限码字符串或数组，挂载时判断显示。 |
| 动态按钮或组合判断 | 使用 `useAccess().hasAccessByCodes`，用于 `v-if`、计算属性或操作配置。多个权限码任一命中即通过。 |
| 表格操作列 | 使用 ECWMS 的 `VbenTableAction`，通过 `auth` 声明权限码，并传入 `hasPermission` 回调。单个码转为数组后交给 `hasAccessByCodes` 判断。 |

#### 接口权限与数据范围

后端根据当前登录的权限身份校验接口权限并判定数据范围。前端根据返回的菜单、权限码和接口结果控制入口和操作显示。

### 按业务模块和对象组织代码

业务模块取后端 `modules` 下划分的模块名。前端业务目录与后端接口的模块、对象两段保持一致，统一使用小写短横线命名。例如 `/rights/sys-user` 对应模块 `rights` 和对象 `sys-user`。

```text
src/
├── views/rights/sys-user/
│   └── index.vue
└── api/rights/sys-user/
    ├── index.ts
    └── model.ts
```

- `views/<业务模块>/<业务对象>/` 存放页面和交互组件。页面通过对应 API 模块调用业务接口。
- `api/<业务模块>/<业务对象>/index.ts` 在模块内部定义接口基础路径，例如 `/rights/sys-user`，并通过统一的 `requestClient` 实现和导出请求函数。
- `api/<业务模块>/<业务对象>/model.ts` 定义该对象的查询参数、写入参数和响应数据类型。分页类型复用 `@vben/types` 中的 `PageQuery` 和 `PageResult`，响应类型对应解包后的数据。

## 【推荐】

### 统一常用按钮命名

本条适用于本项目基于 Vben 的中文前端。按按钮实际执行的业务动作命名。同一动作在不同页面的工具栏和行操作中优先使用相同名称。

| 场景 | 推荐按钮名称 | 使用口径 |
| --- | --- | --- |
| 记录操作 | **新增、修改、查看、删除** | 编辑已有记录用「修改」，打开只读详情用「查看」。 |
| 列表与检索 | **查询、搜索、重置、刷新、重试** | 应用筛选条件取数用「查询」，关键词检索用「搜索」。恢复默认条件用「重置」，按当前条件重新加载用「刷新」，再次执行失败的操作用「重试」。 |
| 表单与对话框 | **保存、提交、确认、取消、关闭、返回** | 持久化编辑结果用「保存」，送入下一业务环节用「提交」。通用确认用「确认」，需要说明后果时写出动作，如「确认删除」。放弃当前操作用「取消」，退出弹窗或面板用「关闭」，回到上一层用「返回」。 |
| 文件操作 | **导入、导出、下载** | 从文件读取业务数据用「导入」，根据业务数据生成文件用「导出」，获取已有文件或模板用「下载」。 |
| 业务状态 | **审核、撤审、停用、启用** | 撤销已完成的审核用「撤审」，切换业务可用状态用「启用」「停用」。服务运行控制沿用「启动」「停止」「重启」。 |

「移除」用于解除关联，「作废」用于使记录失效并保留历史，「撤回」用于业务允许收回已发出或已发布内容的场景。需要交代对象、范围或结果时，可写「批量审核」「下载模板」「确认出库」。

**正例**　筛选区使用「查询」「重置」，列表加载失败后提供「重试」。

**反例**　两个按钮都打开记录的只读详情，一处写「查看」，另一处写「详情」。
