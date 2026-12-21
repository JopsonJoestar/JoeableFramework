# 数据表格

ECWMS 在 [VXE 适配层](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/src/adapter/vxe-table.ts)注册表格配置和表单适配。业务页面从 `@joeable/core/adapter/vxe-table` 导入 `useVbenVxeGrid`，以便使用一致的分页和交互规则。

组件封装位于[工作区插件目录](https://github.com/JopsonJoestar/JoeableFramework/tree/main/joeable-frontend-modules/joeable-admin-monorepo/packages/effects/plugins/src/vxe-table/)。应用级配置集中放在适配层，页面只声明列、查询及交互。

## 连接服务端分页

下面的组件演示最小用户列表。`getSysUserPage` 已通过应用请求客户端提取业务数据，查询函数直接返回 `items` 和 `total` 所在的分页对象。

```vue
<script setup lang="ts">
import type { SysUserRow } from '../../../api/rights/sys-user/model';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { getSysUserPage } from '../../../api/rights/sys-user';

const [Grid] = useVbenVxeGrid<SysUserRow>({
  gridOptions: {
    rowConfig: { keyField: 'sysUserId' },
    columns: [{ field: 'sysUserCode', title: '用户代码' }],
    pagerConfig: { enabled: true, pageSize: 20 },
    proxyConfig: {
      ajax: {
        query: ({ page }) =>
          getSysUserPage({ page: page.currentPage, pageSize: page.pageSize }),
      },
    },
  },
});
</script>

<template>
  <Grid />
</template>
```

## 处理筛选与刷新

- 将 `currentPage` 转为后端的 `page`。修改筛选条件时回到第一页。
- 启用状态有三种取值。未选择时省略，选择停用时传 `false`。使用真值判断会丢失停用条件。
- 保存或启停成功后，使用 `useVbenVxeGrid` 返回的第二项调用 `query()` 重新加载列表。区分加载失败和查询结果为空，失败时允许重试。

## 表格行操作

在 `columns` 中声明右侧固定列，用 `slots.default` 指向同名插槽。下面给用户列表增加一个查看入口。`field` 标识操作列，`actions` 是插槽名，`row` 是当前行的数据。整列只有查看操作时，无查看权限就隐藏该列。

```vue
<script setup lang="ts">
import type { SysUserRow } from '../../../api/rights/sys-user/model';

import { JoeTableAction } from '@joeable/ui';

import { useVbenVxeGrid } from '@joeable/core/adapter/vxe-table';
import { useSysRights } from '@joeable/core/hooks/use-sys-rights';
import { $t } from '@joeable/core/locales';

const props = defineProps<{
  rows: SysUserRow[];
  view: (sysUserId: string) => Promise<void>;
}>();
const { hasPermission } = useSysRights();
const permission = 'Admin:Rights:SysUser:GetById';
const [Grid] = useVbenVxeGrid<SysUserRow>({
  gridOptions: {
    rowConfig: { keyField: 'sysUserId' },
    columns: [
      { field: 'sysUserCode', title: $t('admin.sysUser.account') },
      {
        field: 'operation',
        title: $t('common.field.operation'),
        width: 96,
        fixed: 'right',
        visible: hasPermission(permission),
        slots: { default: 'actions' },
      },
    ],
  },
});
</script>

<template>
  <Grid :table-data="props.rows">
    <template #actions="{ row }">
      <JoeTableAction
        :has-permission="hasPermission"
        :more-text="$t('common.action.more')"
        :actions="[
          {
            key: 'view',
            type: 'view',
            text: $t('common.action.detail'),
            auth: permission,
            onClick: () => props.view(row.sysUserId),
          },
        ]"
      />
    </template>
  </Grid>
</template>
```

这里由父组件提供列表数据和查看回调。使用上面的服务端分页时保留 `proxyConfig`，由表格查询数据即可。多操作页面用 `v-bind="actionsFor(row)"` 传入两组操作，并根据[容器宽度](../../../ecwms/development/index.md#行操作布局)同时调整列宽和行内数量。按钮分配与权限过滤见 [JoeTableAction](./joeable.md#joetableaction)。

完整的列、操作栏与权限配置见[用户管理](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/rights/sys-user/index.vue)。

## 插件与类型

| 导出                  | 类型 | 说明           |
| --------------------- | ---- | -------------- |
| `setupVbenVxeTable`   | 函数 | 初始化配置函数 |
| `useVbenVxeGrid`      | 函数 | 表格组合式函数 |
| `VbenVxeGrid`         | 组件 | 表格组件       |
| `VxeTableGridColumns` | 类型 | 表格列类型     |
| `VxeTableGridOptions` | 类型 | 表格配置类型   |
| `VxeGridProps`        | 类型 | 表格 Props     |
| `VxeGridListeners`    | 类型 | 表格事件类型   |

需要直接接入插件的应用可以使用以下导入。

```ts
import {
  setupVbenVxeTable,
  useVbenVxeGrid,
  VbenVxeGrid,
} from '@vben/plugins/vxe-table';
```

## 初始化

公共包已在 `packages/business/core/src/adapter/vxe-table.ts` 完成注册。页面从 `@joeable/core/adapter/vxe-table` 使用表格，其他应用接入时在适配层初始化。

```ts
import { setupVbenVxeTable } from '@vben/plugins/vxe-table';
import { useVbenForm } from './form';

setupVbenVxeTable({
  configVxeTable: (vxeUI) => {
    // 在这里按应用要求设置表格默认值
  },
  useVbenForm,
});
```

## 类型

```ts
import type {
  VxeTableGridOptions,
  VxeGridProps,
} from '@vben/plugins/vxe-table';
```

同一个应用只初始化一次，页面无需再次调用 `setupVbenVxeTable`。
