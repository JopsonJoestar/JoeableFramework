# Joeable Web 前端

## 强制

### 代码归属与导入

先读[前端工作区边界](../../../../joeable-frontend-modules/joeable-admin-monorepo/AGENTS.md)。以下路径相对于 `joeable-frontend-modules/joeable-admin-monorepo/`。应用放在 `apps/<应用>/`，公共业务包放在 `packages/business/<包名>/`。未经明确授权禁止修改受保护的框架和工程目录。

| 归属 | 维护内容 |
| --- | --- |
| `apps/<应用>/` | 本应用的业务页面、接口、权限码、资源、翻译、品牌、首页和偏好。ECWMS 的仓储流程与业务选择器留在 `apps/ecwms/`。 |
| [`@joeable/core`](../../../../joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/package.json) | 应用启动、登录与个人中心、布局、会话、路由、权限、请求、字典数据源、表单和表格适配。 |
| [`@joeable/admin`](../../../../joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/package.json) | 用户、组织、角色、权限身份、资源授权、字典、文件和日志管理。 |
| [`@joeable/designer`](../../../../joeable-frontend-modules/joeable-admin-monorepo/packages/business/designer/package.json) | 报表中心、设计器、运行预览与通用打印入口。业务单据的打印条件、报表编码和参数由调用方提供。 |

- 依赖工作区包时，在使用方声明 `workspace:*` 依赖。跨包业务代码只从目标包 `package.json` 的 `exports` 公开入口导入。应用内的 `#/` 指向本应用的 `src/`。公共包内部用相对路径引用本包文件，禁止反向引用应用。
- 在[应用组装入口](../../../../joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/application.ts)调用 `@joeable/core` 的 `defineApplication`。应用将自己的模块与按需引入的 `adminModule`（`@joeable/admin`）、`designerModule`（`@joeable/designer`）组合。启动流程与品牌配置见[公共业务包接入](../../../../joeable-document-modules/joeable-coding-document/src/framework/frontend/architecture/integration.md#组装公共业务包)。
- 页面、路由、内置资源和中英文文案随所属模块维护。模块通过 `views`、`routes`、`resources`、`resourceLabels` 和 `locales` 注册。组装时检查重复的视图路径、资源文件和语言文件。多个模块共用同一资源分组时，由应用显式合并后注册一次，保留原有菜单顺序和权限码。

### 框架能力复用

- 开发、修改或审查前端代码时，先核对工程实际使用的 Vben 版本及公开 API，再检查应用适配层、Joeable 公共组件和已有同类实现。
- **已有能力满足业务需求时，必须直接复用，禁止重复实现相同功能。** 能通过组件属性、声明式配置、插槽、主题变量或框架偏好完成的功能，禁止自行编写替代逻辑。
- 禁止为已有功能增加同义方法或无独立职责的组合式函数、工具类和组件包装。现有能力只能满足部分需求时，明确缺口，只补充缺失的业务逻辑。
- `@joeable/core` 的适配层统一维护表单、表格等默认配置。页面只声明业务字段、业务事件和必要的配置差异。

### 页面与接口

- 以所属应用或公共包的 `src/` 为根。业务目录与[后端接口](backend.md#接口和命名)的模块、对象两段对应，统一使用小写短横线命名。页面放在 `views/<模块>/<对象>/`，页面内部组件放在该目录的 `components/`。
- 在 `api/<模块>/<对象>/index.ts` 集中定义接口基础路径，业务请求复用 `@joeable/core/api/request` 的 `requestClient`。`model.ts` 定义查询、写入和响应类型。分页复用 `@vben/types` 的 `PageQuery`、`PageResult`，按请求客户端实际解包结果声明返回类型。
- 联动时核对 Controller、DTO、响应处理和权限配置。逐项对照 HTTP 方法、路径、参数位置、字段名与类型、缺省值、业务码和权限码。已有模板接口仅作参考，发现差异时明确受影响的调用方。

### 组件和交互

按场景使用下列组件及公开入口。

| 场景 | 组件或类型 | 引入入口 |
| --- | --- | --- |
| 常规页面内容区顶层 | `Page` | `@vben/common-ui` |
| 模态框、抽屉 | `useVbenModal`、`useVbenDrawer` | `@vben/common-ui` |
| 查询、新增、编辑表单 | `useVbenForm`、`VbenFormSchema`、`VbenFormProps` | `@joeable/core/adapter/form` |
| 表格 | `useVbenVxeGrid`、`VxeTableGridOptions` | `@joeable/core/adapter/vxe-table` |
| 列表查询 | `usePageQuery` | `@joeable/core/hooks/use-page-query` |
| 身份与权限 | `useSysRights` | `@joeable/core/hooks/use-sys-rights` |
| 行操作宽度与数量 | `useTableActions` | `@joeable/core/hooks/use-table-actions` |
| [国际化](../../../../joeable-document-modules/joeable-coding-document/src/ecwms/development/locales.md#选择语言文件) | `$t` | `@joeable/core/locales` |
| 日期时间格式化 | `formatDateTime` | `@joeable/core/utils/date-util` |
| 文件上传 | `uploadSysFile` | `@joeable/admin/files` |
| 报表预览与打印 | `useReportPreview` | `@joeable/designer/preview` |
| 卡片列表 | `JoeCardList` | `@joeable/ui` |
| 字典选择、字典展示 | `JoeDictSelect`、`JoeDictTag` | `@joeable/ui`，表单可直接使用已注册的 `JoeDictSelect` |
| ECWMS 业务资料选择 | `WarehouseSelect`、`CustomerSelect` | `#/components/basedata` |
| 移动端判断、语言偏好 | `usePreferences` | `@vben/preferences` |
| 表格及卡片行操作 | `JoeTableAction`、`JoeTableActionItem` | `@joeable/ui` |
| 详情、独立裁剪 | `VbenDescriptions`、`VCropper` | `@vben/common-ui` |

组件注册和渲染器由应用启动流程及适配层维护。表单内单图上传裁剪复用已注册的 `Upload`，按需设置 `crop`、`aspectRatio`。

- ECWMS 表格及卡片的行操作必须使用 `JoeTableAction`。禁止新增直接使用 `VbenTableAction` 的业务行操作，禁止各页面自行拼装重复的行操作按钮组和更多菜单。列表顶部工具栏独立配置。
- 已有预设的动作必须优先通过 `type` 指定，复用默认的离线 Lucide 图标、颜色和按钮样式。每项使用稳定且在本行唯一的 `key`。
- 先过滤权限和 `ifShow` 条件，再按 `maxVisible` 分配行内名额。默认上限由公共组件维护。超出的常用操作与固定的 `dropdownActions` 放入菜单。菜单为空时隐藏入口。
- 行操作需要适配移动端或语言时，复用 `useTableActions` 提供的 `actionWidth` 和 `maxVisible`。该组合式函数读取框架偏好，页面禁止自行监听宽度计算操作列宽或可见按钮数。
- 更多入口必须使用国际化的纯文字「更多」，禁止使用三点图标。常用操作移入菜单后仍须保留禁用、加载、防重复提交、危险操作确认等保护。

### 表单与响应式布局

- 查询、新增和编辑表单统一使用横向标签。页面可用 Flex、Grid 组织内容区域，表单字段交给 Vben 排列，禁止在业务页面另建表单网格或重复封装布局逻辑。
- 通过 `wrapperClass` 和工程已有容器样式声明布局。查询表单必须具有有效的宽度容器。弹窗、抽屉及内部选择器按各自可用宽度排列。字段跨列使用 `formItemClass` 等原生配置，日期范围应完整显示起止值。
- 禁止用 JavaScript 自行判断布局断点、监听窗口或容器宽度计算表单列数。头像裁剪、图表绘制等确需尺寸的场景可测量自身区域。
- 优先使用框架样式、主题变量及 Tailwind CSS 工具类，避免不必要的固定宽高和样式覆盖。禁止重复实现深浅主题或移动端适配机制，禁止为局部业务覆盖框架全局样式。

### 查询区

[表单适配层](../../../../joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/src/adapter/form.ts)的 `queryFormOptions` 统一维护查询默认值，下面摘录其中一部分。[表格适配层](../../../../joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/src/adapter/vxe-table.ts)接入这些配置，并通过 `formClass` 提供 `@container`。普通列表通过 `formOptions` 声明查询字段和业务事件，不在页面复制默认配置或断点。

```typescript
const queryFormOptions = {
  layout: 'horizontal',
  compact: true,
  collapsed: true,
  collapsedRows: 1,
  showCollapseButton: true,
  collapseTriggerResize: true,
  actionLayout: 'rowEnd',
  submitOnEnter: true,
};
```

- 宽屏普通列表默认一行，优先排列三个常用条件，行尾使用原生查询、重置操作。窄屏由框架自动排列。常用条件含日期范围时，复用 `rangeQueryClass` 并按需配置字段跨列。
- 多条件查询使用 Vben 原生展开和收起。简单查询可设 `showCollapseButton: false`。禁止自行计算折叠字段、统计或额外显示隐藏条件数量。展开和收起不得改变已提交的查询条件。

### 路由和权限

- 应用在 `preferences.ts` 将 `app.accessMode` 默认设为 `mixed`。`coreRoutes` 承载根布局和登录页。个人中心、超管运维和独立报表预览走本地路由，后台授权的业务页面由菜单下发。`core` 先过滤与[网页保留路由](../../../../joeable-document-modules/joeable-coding-document/src/admin/rights/sys-res.md#网页保留路由)冲突的菜单。其余路由由 Vben 合并，同层同名时以后端字段为准。
- [网页菜单](../../../../joeable-document-modules/joeable-coding-document/src/ecwms/development/resources.md#注册页面)配置路由名、路径和组件。`component` 相对所属模块的 `src/views/` 填写，以 `/` 开头，省略 `.vue` 和包名。菜单解析和资源编辑器共用已注册的视图清单。迁移页面时保留已有组件路径，内部组件不注册为菜单。
- 以[资源权限](../../../../joeable-document-modules/joeable-coding-document/src/admin/rights/sys-res.md#类型与授权)的 `sys_res.permission` 为准，命名遵循[功能权限码](backend.md#功能权限码)。菜单和按钮分别授权。
- 前端从 `GET /system/login/context` 获取当前身份、菜单和权限码，结合接口结果控制显示。后端负责接口鉴权及数据范围。内置资源由管理员导入并授权，注册模块不会自动修改授权。
- 复用 `useSysRights()` 的身份和权限判断。多个页面需要共用新的判断时，才在所属模块统一封装。

| 使用位置 | 判断方式 |
| --- | --- |
| 固定模板按钮 | `v-access:code="permissionCode"`，传入权限码字符串或数组，挂载时判断。 |
| 动态显示或组合条件 | `useSysRights().hasPermission` 允许超管通过，普通身份命中数组中任一权限码即通过。要求同时具备多项权限时，分别判断并用 `&&` 组合。 |
| 仅按权限码判断 | Vben 的 `useAccess().hasAccessByCodes` 接收数组，任一权限码命中即通过，不额外判断超管身份。 |
| 表格及卡片行操作 | 配置 `auth` 时必须给 `JoeTableAction` 传入 `useSysRights()` 提供的 `hasPermission`。无权限的操作隐藏，禁用的操作仍显示。 |

### 静态检查与编码习惯

具体规则以工程的 Oxlint、ESLint 和 Oxfmt 配置为准。修改前、每批修改后和交付前按[前端与联动](test.md#前端与联动)检查。

- 拼接变量和文字时使用模板字符串。运行时枚举常量与对应的 TypeScript 类型分别命名，例如 `ResourceType` 和 `ResourceTypeCode`。
- 返回值保持一致。函数有分支返回业务值时，无结果的分支按契约显式返回 `undefined` 或 `null`。优先通过类型收窄和存在性检查处理可空值，避免非空断言。
- 数组回调只需要当前元素时，用箭头函数显式传入该元素，避免把索引和数组误传给被调用的方法。
- 用提前返回或具名变量拆解复杂否定条件和嵌套三元表达式。异步表单校验先解构 `valid`，再判断是否继续。
- 测试中避免条件断言。单选、多选等场景的预期值随用例数据一起声明，统一执行断言。必须触发的 DOM 操作先断言元素存在，避免可选链跳过操作。
- Vue 模板遵循[组件和交互](#组件和交互)约定和工程格式。导入分组、具名导入和联合类型排序交由现有工具处理。

### 交付前复核

对本次新增代码和涉及的功能逐项复核，包含未跟踪的新文件。发现本次引入的违规实现必须修正并重新验证，无关的历史问题按[前端与联动](test.md#前端与联动)单独报告。

1. 是否核对了当前框架版本、代码归属、跨包公开入口及受影响的应用？
2. 是否重复实现了框架、适配层或公共组件已有的功能？
3. 新增组件、组合式函数和工具方法是否各有独立职责？
4. 是否自行监听宽度、判断断点或计算表单列数和折叠字段？
5. 是否在表单组件外手写了字段网格？
6. 表单、表格、详情及行操作是否使用[统一组件](#组件和交互)？
7. 是否存在重复配置、不必要的固定宽高或样式覆盖？
8. 中英文、深浅主题和窄屏下是否都能正常操作？
9. 查询、分页、跨页选择和业务联动是否符合原有契约？
10. 是否完成适用的静态检查、类型检查、测试、构建及[浏览器验收](test.md#浏览器验收)？

## 推荐

- 常用操作按查看、新增、修改、删除排列。权限身份、资源授权等专用操作根据使用频率和剩余位置安排。
- 按业务场景选择[行操作配置](#组件和交互)。移动端可将多项操作全部收进「更多」，日志等只有查看操作的列表可直接展示。
- 同一业务动作在工具栏和行操作中使用一致的中文名称。记录操作用「新增、修改、查看、删除」，检索用「查询、搜索、重置、刷新、重试」，表单用「保存、提交、确认、取消、关闭、返回」。
- 审批和状态操作用「审核、撤审、停用、启用」，文件操作用「导入、导出、下载、打印」。解除关联用「移除」，保留历史并使记录失效用「作废」，收回已发出的请求用「撤回」。服务运行控制用「启动、停止、重启」。

## 示例

- **公共页面**　用户管理在 `packages/business/admin/src/` 下维护 `views/rights/sys-user/index.vue` 和 `api/rights/sys-user/`。路由为 `/rights/sys-user`，菜单组件仍填 `/rights/sys-user/index`。
- **应用页面**　入库订单在 `apps/ecwms/src/views/locin/order/index.vue`。单据状态、查看和打印权限由[入库订单打印](../../../../joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/views/locin/components/use-order-print.ts)判断，通过 `useReportPreview()` 打开公共预览。
- **权限**　用完整和受限身份分别验证行内按钮及更多菜单。用户管理中本人账号保留允许的操作，角色管理中标准操作有空位时资源授权可以补位。
- **交互**　两个入口都打开同一个只读详情页时，均可用「查看」。需要区分影响范围时可用「批量审核」。

在表格行或卡片的操作插槽中使用同一组件。以下示例由页面传入查看回调和权限码。

```vue
<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';
import { JoeTableAction } from '@joeable/ui';

const props = defineProps<{ permission: string; view: () => void }>();
const { hasPermission } = useSysRights();

function actionsFor(): JoeTableActionItem[] {
  return [
    {
      key: 'view',
      type: 'view',
      text: $t('common.action.detail'),
      auth: props.permission,
      onClick: props.view,
    },
  ];
}
</script>

<template>
  <JoeTableAction
    :actions="actionsFor()"
    :has-permission="hasPermission"
    :more-text="$t('common.action.more')"
  />
</template>
```

在业务代码中明确传参和校验结果。

```typescript
const names = ids.map((id) => getName(id));
const permission = `${prefix}UpdateById`;

const { valid } = await form.validate();
if (!valid) return;
```

在组件测试中使用 Vitest 的 `assert` 验证元素存在后再点击。

```typescript
const button = container.querySelector('button');
assert.isNotNull(button);
button.click();
```
