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
| 表格及卡片行操作 | `JoeTableAction`、`JoeTableActionItem` | `@joeable/ui` |
| 详情、独立裁剪 | `VbenDescriptions`、`VCropper` | `@vben/common-ui` |

组件注册、默认设置和渲染器由应用启动流程及适配层维护，页面只声明自己的表单和表格配置。表单内单图上传裁剪复用已注册的 `Upload`，按需设置 `crop`、`aspectRatio`。

- ECWMS 表格及卡片的行操作必须使用 `JoeTableAction`。禁止新增直接使用 `VbenTableAction` 的业务行操作，禁止各页面自行拼装重复的行操作按钮组和更多菜单。列表顶部工具栏独立配置。
- 已有预设的动作必须优先通过 `type` 指定，复用默认的离线 Lucide 图标、颜色和按钮样式。每项使用稳定且在本行唯一的 `key`。
- 先过滤权限和 `ifShow` 条件，再按 `maxVisible` 分配行内名额。默认上限由公共组件维护。超出的常用操作与固定的 `dropdownActions` 放入菜单。菜单为空时隐藏入口。
- 更多入口必须使用国际化的纯文字「更多」，禁止使用三点图标。常用操作移入菜单后仍须保留禁用、加载、防重复提交、危险操作确认等保护。

### 路由和权限

- 应用在 `preferences.ts` 将 `app.accessMode` 默认设为 `mixed`。`coreRoutes` 承载根布局、登录等基础页面。本地入口用应用权限路由，后台授权的业务页面由菜单下发。同层同名路由合并时以后端字段为准。
- `WEBSITE` 页面菜单配置路由名、路径和组件。普通页面的 `component` 相对 `src/views/` 填写，以 `/` 开头并省略 `.vue`。布局组件使用应用注册的布局键。
- 以[资源权限](../../../../joeable-document-modules/joeable-coding-document/src/admin/rights/sys-res.md#类型与授权)的 `sys_res.permission` 为准，命名遵循[功能权限码](backend.md#功能权限码)。菜单和按钮分别授权。
- 前端从权限码接口加载当前权限身份的权限码数组，结合菜单和接口结果控制显示。后端负责接口鉴权及数据范围。
- 多个页面需要共用同一权限判断时，才在应用适配层统一封装。

| 使用位置 | 判断方式 |
| --- | --- |
| 固定模板按钮 | `v-access:code="permissionCode"`，传入权限码字符串或数组，挂载时判断。 |
| 动态显示或组合条件 | `useAccess().hasAccessByCodes` 接收数组，任一权限码命中即通过。 |
| 表格及卡片行操作 | 配置 `auth` 时必须给 `JoeTableAction` 传入 `useSysRights()` 提供的 `hasPermission`。无权限的操作隐藏，禁用的操作仍显示。 |

### 静态检查与编码习惯

具体规则以工程的 Oxlint、ESLint 和 Oxfmt 配置为准。修改前、每批修改后和交付前按[前端与联动](test.md#前端与联动)检查。

- 拼接变量和文字时使用模板字符串。运行时枚举常量与对应的 TypeScript 类型分别命名，例如 `ResourceType` 和 `ResourceTypeCode`。
- 返回值保持一致。函数有分支返回业务值时，无结果的分支按契约显式返回 `undefined` 或 `null`。优先通过类型收窄和存在性检查处理可空值，避免非空断言。
- 数组回调只需要当前元素时，用箭头函数显式传入该元素，避免把索引和数组误传给被调用的方法。
- 用提前返回或具名变量拆解复杂否定条件和嵌套三元表达式。异步表单校验先解构 `valid`，再判断是否继续。
- 测试中避免条件断言。单选、多选等场景的预期值随用例数据一起声明，统一执行断言。必须触发的 DOM 操作先断言元素存在，避免可选链跳过操作。
- Vue 模板遵循[组件和交互](#组件和交互)约定和工程格式。导入分组、具名导入和联合类型排序交由现有工具处理。

## 推荐

- 常用操作按查看、新增、修改、删除排列。权限身份、资源授权等专用操作根据使用频率和剩余位置安排。
- 按业务场景、容器宽度和移动端布局覆盖 `maxVisible`。多操作的窄列可全部收起，日志等只有查看操作的列表可直接展示。

- 同一业务动作在工具栏和行操作中使用一致的中文名称。记录操作用「新增、修改、查看、删除」，检索用「查询、搜索、重置、刷新、重试」，表单用「保存、提交、确认、取消、关闭、返回」。
- 审批和状态操作用「审核、撤审、停用、启用」，文件操作用「导入、导出、下载、打印」。解除关联用「移除」，保留历史并使记录失效用「作废」，收回已发出的请求用「撤回」。服务运行控制用「启动、停止、重启」。

## 示例

- **目录**　`/rights/sys-user` 对应 `views/rights/sys-user/index.vue`、`api/rights/sys-user/index.ts` 和 `api/rights/sys-user/model.ts`。
- **菜单**　`/dashboard/analytics/index` 指向 `src/views/dashboard/analytics/index.vue`。
- **权限**　用完整和受限身份分别验证行内按钮及更多菜单。用户管理中本人账号保留允许的操作，角色管理中标准操作有空位时资源授权可以补位。
- **交互**　两个入口都打开同一个只读详情页时，均可用「查看」。需要区分影响范围时可用「批量审核」。

在表格行或卡片的操作插槽中使用同一组件。以下示例由页面传入查看回调和权限码。

```vue
<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import { JoeTableAction } from '@joeable/ui';

import { useSysRights } from '#/hooks/use-sys-rights';
import { $t } from '#/locales';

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
