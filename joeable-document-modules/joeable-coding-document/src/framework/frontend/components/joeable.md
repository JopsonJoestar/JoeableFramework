# Joeable UI

`@joeable/ui` 为管理页面提供图标选择、字典展示、卡片列表和行操作。组件位于 `packages/effects/joeable/`，由应用提供主题、语言和字典数据。

## 组件概览

| 需求 | 组件或函数 |
| --- | --- |
| 为菜单选择本地图标 | [JoeIconSelect](#joeiconselect) |
| 在表单里选择编码 | `JoeDictSelect` |
| 在列表中显示标签 | `JoeDictTag` |
| 在组合式函数中读取选项 | `useJoeDict` |
| 从卡片列表选中一条主记录 | `JoeCardList` |
| 在表格或卡片中执行行操作 | [JoeTableAction](#joetableaction) |

## JoeIconSelect

从本地 Lucide 图标库选择图标，值为 `lucide:名称`。例如在资源表单中使用以下写法。

```vue
<script setup lang="ts">
import { ref } from 'vue';

import { JoeIconSelect } from '@joeable/ui';

const icon = ref<string>();
</script>

<template>
  <JoeIconSelect v-model="icon" allow-clear placeholder="请选择图标" />
</template>
```

- `v-model` 使用 `string | undefined`。清空时值为 `undefined`。用户改变选项时触发 `change`，外部赋值仅更新回显。
- `disabled` 禁止选择和清空。`labels` 可提供搜索、清空、计数及无效值提示，见 [JoeIconSelectProps](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/effects/joeable/icon/types.ts)。
- 支持英文名称、完整编码、别名和常用中文关键词。每页显示 48 个主图标。回显时定位选中项，别名对应到主图标。未知值保留原文并提示重新选择。
- 按回车或向下键展开，在搜索框按向下键进入图标区，方向键移动，回车选择，Esc 关闭。
- 动态展示可从 `@joeable/ui/icon` 导入 `resolveLucideIcon` 和 `Icon`。只渲染解析成功的本地图标。图标集由 `@iconify/json/json/lucide.json` 提供，使用 `@iconify/vue/offline` 渲染。应用层负责图标编码映射。

## 字典和列表

应用通过 `joeDictKey` 提供 [JoeDictSource](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/effects/joeable/dict/types.ts)。下面用组织类型说明选择器、标签和文本如何共享相同的编码。

```vue
<script setup lang="ts">
import { ref } from 'vue';
import { JoeDictSelect, JoeDictTag, useJoeDict } from '@joeable/ui';
import { SysDictCode } from '#/api/basedata/sys-dict/model';

const type = ref<string>();
const orgTypes = useJoeDict(SysDictCode.SYS_ORG_TYPE);
</script>

<template>
  <JoeDictSelect
    v-model="type"
    :dict-code="SysDictCode.SYS_ORG_TYPE"
    allow-clear
  />
  <JoeDictTag :dict-code="SysDictCode.SYS_ORG_TYPE" :code="type" />
  <span>{{ orgTypes.getLabel(type) }}</span>
</template>
```

### 选择与回显

- `JoeDictCode` 为 `number | string`。单选时 `JoeDictSelect` 的 `modelValue` 是一个编码，清空返回 `undefined`。多选传入 `multiple` 并绑定 `JoeDictCode[]`，清空返回 `[]`。停用项仅供回显。`allowedCodes` 和 `disabledCodes` 按类型和值精确匹配。

- 数字用动态绑定，例如 `<JoeDictTag dict-code="LOCOUT_STATUS" :code="0" />` 显示「暂存」。`useJoeDict('LOCOUT_STATUS').getLabel(70)` 默认返回「装车完成」。字符串编码使用 `code="1"` 等形式，保留前导零。

- `JoeDictTag` 可传 `text` 仅显示文本，缺失编码回显原值，空值默认留白，传入 `placeholder` 可指定空值文案。标签、列表和预览通过 `getDictTagProps()` 统一展示预设色和自定义色。自定义色使用实色背景，按亮度选黑字或白字。未指定或无效时使用默认样式。`useJoeDict` 同时提供 `items`、`options`、`loading`、`getItem`、`getColor` 和 `refresh()`。

- Vben Form 使用 `component: 'JoeDictSelect'` 并在 `componentProps` 指定 `dictCode`。单选必填可用 `selectRequired`，多选必填使用能识别空数组的 `required`。保留编码常量用于业务判断，不按显示文本判断权限。

自定义字典可以直接传入编码，例如 `dict-code="TRANSPORT_TYPE"`。前提是应用已经提供该字典。选项的读取与刷新见 [Admin 数据字典](../../../admin/basedata/sys-dict.md#字典数据源与组件)。

### 卡片列表

[JoeCardList](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/effects/joeable/ui/joe-card-list/index.vue) 用 `items` 提供数据，用 `itemKey` 函数提取每张卡片的键，用 `v-model` 绑定选中的键。标题、筛选和分页分别放在 `header`、`filters`、`footer` 插槽。列表独立滚动，`item` 与 `item-actions` 分别处理选择和行操作，加载或禁用期间均不可操作。`empty` 用于空数据及失败重试。

在主从列表中，按选中的主键查询明细。维护卡片本身的操作见[卡片行操作](#卡片行操作)。

## JoeTableAction

### 适用场景

在[表格操作列](./vxe-table.md#表格行操作)或 `JoeCardList` 卡片上使用 `JoeTableAction`，让用户直接处理一条记录。页面提供操作名称、权限条件和回调。组件决定哪些操作可见、哪些留在行内，哪些收入「更多」菜单。新增用户、刷新列表等面向整页的操作放在工具栏。

### 基本使用

下面把[权限身份抽屉](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/rights/sys-rights/components/sys-rights-drawer.vue)中一条可管理身份的操作提取为示例。修改、删除放入 `actions`，启停固定放入 `dropdownActions`。父组件负责打开编辑表单和确认对话框。

```vue
<script setup lang="ts">
import type { JoeTableActionItem } from '@joeable/ui';

import { computed } from 'vue';

import { JoeTableAction } from '@joeable/ui';

import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';

const props = defineProps<{
  enabled: boolean;
  edit: () => void;
  confirmChange: (action: 'delete' | 'disable' | 'enable') => void;
}>();
const { hasPermission } = useSysRights();
const prefix = 'Admin:Rights:SysRights:';
const actions = computed<JoeTableActionItem[]>(() => [
  {
    key: 'edit',
    type: 'edit',
    text: $t('common.action.edit'),
    auth: `${prefix}UpdateById`,
    onClick: props.edit,
  },
  {
    key: 'delete',
    type: 'delete',
    text: $t('common.action.delete'),
    auth: `${prefix}DeleteById`,
    onClick: () => props.confirmChange('delete'),
  },
]);
const dropdownActions = computed<JoeTableActionItem[]>(() => {
  const toggle = props.enabled ? 'disable' : 'enable';
  return [
    {
      key: toggle,
      type: toggle,
      text: $t(`common.action.${toggle}`),
      auth: `${prefix}Enabled`,
      onClick: () => props.confirmChange(toggle),
    },
  ];
});
</script>

<template>
  <JoeTableAction
    :actions="actions"
    :dropdown-actions="dropdownActions"
    :has-permission="hasPermission"
    :more-text="$t('common.action.more')"
  />
</template>
```

三项均获授权时，已启用的身份显示「修改」「删除」「更多」，点开「更多」可选择「停用」。如果只授予修改权限，行内只显示「修改」。只读身份由抽屉直接显示只读标记和原因。

### 表格行操作

根据插槽传入的 `row` 构造操作。以下是[用户管理](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/rights/sys-user/index.vue)中修改按钮的等价权限条件。`open` 是页面的抽屉打开函数，先请求用户详情，再填充表单。

```ts
function editAction(row: SysUserRow): JoeTableActionItem {
  return {
    key: 'edit',
    type: 'edit',
    text: $t('common.action.edit'),
    auth: 'Admin:Rights:SysUser:UpdateById',
    ifShow:
      canModifyAccount(row.sysUserId) &&
      hasPermission('Admin:Rights:SysUser:GetById'),
    onClick: () => open(row, 'edit'),
  };
}
```

按业务场景决定要传入的操作。

| 页面 | 行操作 |
| --- | --- |
| [用户管理](../../../admin/rights/sys-user.md#列表与行操作) | 查看和修改读取详情。权限身份使用账号摘要。可编辑时查看收入菜单，启停、重置密码及删除均从菜单进入 |
| [角色管理](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/rights/sys-role/index.vue) | 目标是当前角色的直接下级且有授权树权限时，提供「资源授权」 |
| [文件管理](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/basedata/sys-file/index.vue) | 按文件扩展名决定能否预览。下载和删除各自检查权限 |
| [操作日志](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/logging/sys-log/index.vue)、[登录日志](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/logging/sys-login-log/index.vue) | 仅提供查看。无详情权限时，页面隐藏整列 |

### 卡片行操作

[数据字典](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/basedata/sys-dict/index.vue)把选中卡片和维护字典分开。卡片正文用来选择字典、查看明细，底部的 `item-actions` 接收所在卡片的 `item`。即使另一张卡片已选中，点击「修改」也会打开这张卡片对应的字典。

```vue
<template>
  <JoeCardList
    :items="rows"
    :item-key="(row) => row.sysDictId"
    :model-value="current?.sysDictId"
    :loading="loading"
    :disabled="syncing"
    @update:model-value="selectDictById"
  >
    <template #item="{ item }">{{ item.sysDictName }}</template>
    <template #item-actions="{ item }">
      <JoeTableAction
        v-bind="actions(item)"
        align="end"
        :more-text="$t('common.action.more')"
      />
    </template>
  </JoeCardList>
</template>
```

`actions(item)` 返回两组操作。内置字典隐藏删除和启停，保存或加载期间可用 `disabled` 保留按钮位置。行内按钮和菜单项都阻止点击事件冒泡，避免触发外层的选择事件。

### 操作类型与预设

用 `type` 选择[预设](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/effects/joeable/ui/joe-table-action/presets.ts)，用 `text` 提供本地化名称。下表中的图标名称均带 `lucide:` 前缀。

| 类型 | 用途 | 图标 | 颜色 |
| --- | --- | --- | --- |
| `view`、`preview` | 查看、预览 | `eye` | `cyan` |
| `add`、`addChild` | 新增、新增下级 | `plus` | `green` |
| `edit` | 修改 | `pencil` | `blue` |
| `delete` | 删除 | `trash` | `red` |
| `identity` | 权限身份 | `shield-user` | `purple` |
| `grant` | 资源授权 | `shield-check` | `purple` |
| `enable` | 启用 | `circle-check` | `green` |
| `disable` | 停用 | `circle-pause` | `orange` |
| `resetPassword` | 重置密码 | `key-round` | `orange` |
| `download` | 下载 | `download` | `blue` |

`icon` 和 `color` 分别覆盖预设图标和行内按钮颜色。例如，`icon: 'lucide:eye'` 使用离线图标。无法识别的图标编码只显示文字。省略 `type` 且未指定图标、颜色的普通操作使用默认色和纯文字。

### 操作权限与显示条件

两组操作都先执行以下判断，再计算排列位置。

1. 有 `auth` 时，把权限码或权限码数组交给 `hasPermission`。未传回调或回调未通过就隐藏操作。省略 `auth` 时直接进入下一步。
2. 判断 `ifShow`。布尔值为 `false` 或无参函数返回 `false` 时隐藏操作。省略时显示。
3. 对保留的操作计算可用状态。`disabled` 和 `loading` 都保留操作位置并阻止执行，菜单中显示为不可选。

ECWMS 通过 [useSysRights()](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/src/hooks/use-sys-rights.ts) 提供 `hasPermission`。普通角色持有数组中任一权限码即可通过，超级管理员直接通过权限码检查。要求同时满足多项条件时，按上面的修改示例分别判断。页面决定是否展示入口，接口仍须校验操作权限及目标记录的管理范围。

### 行内操作与更多菜单

`actions` 默认最多留 4 项在行内。优先选择除 `identity`、`grant` 以外的操作，再用这两类操作补足空位。选中后按原声明顺序显示。`dropdownActions` 始终留在菜单，不占行内位置。

为说明默认优先级，假设一个示例列表按「查看、修改、权限身份、删除」声明常用操作，把「停用、重置密码」放在固定菜单。假设六项均可用。

| `maxVisible` | 行内按钮 | 「更多」菜单从上到下 |
| --- | --- | --- |
| `4` | 查看、修改、权限身份、删除 | 停用、重置密码 |
| `3` | 查看、修改、删除 | 权限身份、停用、重置密码 |
| `2` | 查看、修改 | 权限身份、停用、重置密码、删除 |
| `0` | 仅「更多」 | 查看、修改、权限身份、停用、重置密码、删除 |

菜单先收纳未入选的常用项，再追加固定菜单项，最后把危险项集中到底部。两组内各自保持相对顺序。没有菜单项时隐藏「更多」，所有操作都被过滤时整组不渲染。

### 响应式布局

将可用宽度换算为 `maxVisible` 传给组件，同时调整操作列宽度。上限向下取整，负数按 `0` 处理。只有查看操作的日志列表可以保留单个按钮。ECWMS 的容器测量、语言差异和各场景列宽见[行操作布局](../../../ecwms/development/index.md#行操作布局)。

### 异步操作与重复提交

同一行内的两组操作共用一组 `key`。为每个操作指定稳定且唯一的键。直接返回异步任务，组件会在任务结束前拦截同一键的重复执行，即使按钮在此期间移入菜单也有效。

```ts
// 文件管理的下载操作，download 返回 Promise<void>
const downloadAction: JoeTableActionItem = {
  key: 'download',
  type: 'download',
  text: $t('common.action.download'),
  auth: 'Admin:BaseData:SysFile:Download',
  loading: downloading.value.has(row.sysFileId),
  onClick: () => download(row),
};
```

`onClick` 返回的 Promise 无论成功还是失败，组件都会清除内部等待状态。页面传入的 `loading` 仍由页面控制。若回调只启动任务却没有返回 Promise，需要由页面维护加载状态和错误提示。

### 危险操作与确认

`type: 'delete'` 和 `danger: true` 都会把操作标记为危险项。行内按钮默认使用红色，进入菜单后排在普通项下方。两类操作同时存在时显示分隔线。危险标记只影响样式和菜单顺序。

例如，用户管理的删除回调先打开确认框。用户确认后才提交删除请求，成功后刷新列表。若 `onClick` 打开对话框后立即返回，确认按钮的提交状态由对话框管理。

### 键盘操作

| 焦点 | 按键 | 结果 |
| --- | --- | --- |
| 「更多」按钮 | 回车、空格或 ↓ | 展开菜单，聚焦首个可用项 |
| 菜单内 | ↑ 或 ↓ | 在可用项之间循环，跳过禁用和加载项 |
| 菜单内 | 回车或空格 | 执行焦点所在项 |
| 用键盘展开的菜单 | Esc | 关闭菜单，焦点回到「更多」按钮 |

### API 参考

从 `@joeable/ui` 导入 `JoeTableAction` 及 [JoeTableActionProps、JoeTableActionItem、JoeTableActionType](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/effects/joeable/ui/joe-table-action/types.ts)。

**组件属性**

| 属性 | 类型 | 默认值 |
| --- | --- | --- |
| `actions` | `JoeTableActionItem[]` | `[]` |
| `dropdownActions` | `JoeTableActionItem[]` | `[]` |
| `maxVisible` | `number` | `4` |
| `align` | `'start'`、`'center'` 或 `'end'` | `'center'` |
| `moreText` | `string` | `'更多'`，纯文字入口 |
| `hasPermission` | 接收 `string` 或 `string[]`，返回 `boolean` | 未提供，隐藏声明了 `auth` 的项 |

**操作项**

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `key` | `string` | 必填，同一行两组操作内唯一 |
| `text` | `string` | 必填，按钮和菜单共用的文案 |
| `type` | `JoeTableActionType` | [操作预设](#操作类型与预设) |
| `icon`、`color` | `string`、`ButtonColorType` | 本地 Lucide 编码和 Antdv 按钮颜色 |
| `auth` | `string` 或 `string[]` | 交给权限回调的值 |
| `ifShow` | `boolean` 或 `() => boolean` | 业务显示条件 |
| `disabled`、`loading` | `boolean` | 禁用或加载，默认均未开启 |
| `danger` | `boolean` | 标记危险操作，删除预设始终生效 |
| `tooltip` | `string` | 行内提示或菜单项标题 |
| `onClick` | 返回 `void` 或 `Promise<void>` 的无参函数 | 通过闭包传递当前记录，省略时点击不执行任务 |

交互细节见[组件实现](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/effects/joeable/ui/joe-table-action/index.vue)和[行操作测试](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/tests/table-action.test.ts)。
