# 页面、布局与组件

创建管理页面时，从应用已有的页面容器和适配器开始。页面负责把用户操作转换为业务请求，表格、表单、抽屉和弹窗负责交互。

## 选择组件

| 场景 | 入口 | 使用要点 |
| --- | --- | --- |
| 路由页面 | `Page` | 使用页面容器管理高度、内容与工具栏 |
| 分页表格 | [useVbenVxeGrid](./vxe-table.md) | 在查询函数中转换分页参数和筛选值 |
| 表格或卡片行操作 | [JoeTableAction](./joeable.md#joetableaction) | 在[表格操作列](./vxe-table.md#表格行操作)或[卡片操作插槽](./joeable.md#卡片行操作)中传入当前记录的操作 |
| 表单 | `useVbenForm` | 复用应用的组件注册与校验规则 |
| 字典、图标、卡片列表 | [Joeable UI](./joeable.md) | 让应用注入数据源和本地化文案 |
| 图表与动效 | [插件入口](./plugins.md) | 按需导入，避免重复初始化 |

## 页面容器

```vue
<script setup lang="ts">
import { Page } from '@vben/common-ui';
</script>

<template>
  <Page auto-content-height>
    <div class="h-full min-h-0">
      <slot />
    </div>
  </Page>
</template>
```

表格使用自动高度时，父容器需要能计算出有效高度。弹窗和抽屉中的操作应在提交成功后通知列表刷新，失败时保留可修正的表单内容。参考[用户管理页面](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/rights/sys-user/index.vue)。

## 布局与菜单

前端工作区的 `packages/@core/ui-kit/` 管理公共组件以及面向不同 UI 组件库的封装。菜单组件位于 `packages/@core/ui-kit/menu-ui/`。跨应用业务组件见 [Joeable UI](./joeable.md)。

## 顶栏插槽

基础布局位于 `packages/effects/layouts/src/basic/`。顶栏支持多个自定义插槽，使用 `header-left-n` 和 `header-right-n` 命名。将 `n` 替换成排序号，在已有控件之间插入内容。

| 左侧序号 | 位置 |
| --- | --- |
| 0 至 19 | 面包屑之前 |
| 21 及以上 | 面包屑之后 |

| 右侧序号 | 位置 |
| --- | --- |
| 0 至 49 | 全局搜索之前 |
| 51 至 59 | 全局搜索与主题切换之间 |
| 61 至 69 | 主题切换与语言切换之间 |
| 71 至 79 | 语言切换与全屏按钮之间 |
| 81 至 89 | 全屏按钮与通知之间 |
| 91 至 149 | 通知与用户菜单之间 |
| 151 及以上 | 用户菜单之后 |

例如在顶栏左侧使用 `header-left-10` 可以将内容放在面包屑之前。预留已有控件的排序号，缩窄浏览器窗口后再确认插槽内容没有挤占导航。
