# 公共包与组合式函数

前端页面通过公开入口使用通用能力。按依赖关系确定代码归属。多个应用共用的工具和类型可以放在公共包里，依赖具体业务接口的数据获取保留在对应应用。

## 依赖分层

| 位置 | 职责 |
| --- | --- |
| `@core/` | 基础 SDK 和 UI 组件，不引入业务代码或业务包 |
| `@core/base/` | 基础共享层，不引入其他工作区依赖 |
| `@core/composables/src/use-simple-locale/` | 轻量语言切换能力 |
| `business/` | [公共业务包](../architecture/integration.md#组装公共业务包)，由各应用按需组合 |
| `effects/` | 处理依赖框架、组件库或浏览器状态的功能 |

`effects/` 适合放置 Pinia 异步处理、浏览器偏好设置、导航与路由逻辑，以及和组件库耦合的[插件](../components/plugins.md)。本地存储的使用方式见[浏览器存储](./cache.md)。

## 应用接入

先在目标应用的 `package.json` 中检查依赖。需要引入新的工作区包时，在目标应用目录执行对应的命令，例如 `pnpm add '@vben/utils@workspace:*'`。在代码中使用包名导入。

| 需求 | 包 | 工作区位置 |
| --- | --- | --- |
| 路由与公共常量 | `@vben/constants` | `packages/constants/` |
| 审计、分页、用户、选项类型 | `@vben/types` | `packages/types/` |
| 对象、缓存、颜色工具 | `@vben/utils` | `packages/utils/` |
| 组合式函数 | `@vben/hooks` | `packages/effects/hooks/` |
| 共享样式 | `@vben/styles` | `packages/styles/` |
| [图标与品牌资源](./icons.md) | `@vben/icons` | `packages/icons/` |
| [字典与卡片组件](../components/joeable.md)、[表格与卡片行操作](../components/joeable.md#joetableaction) | `@joeable/ui` | `packages/effects/joeable/` |

从 `@joeable/ui` 直接导入 `JoeTableAction` 和类型 `JoeTableActionItem`。公共组件接收操作和权限回调，应用负责判断业务权限和[分配操作列宽度](../../../ecwms/development/index.md#行操作布局)。

## 定义分页与选项类型

`@vben/types` 导出审计、分页、用户类型和 `@vben-core/typings` 的公共类型。分页请求的 `page` 从 1 开始，`pageSize` 指定页大小。响应读取 `total` 和 `items`，其中 `items` 可以为空。

```ts
import type { PageQuery, PageResult, SelectOption } from '@vben/types';
```

## 审计返回类型

列表行或详情需要完整审计信息时，按需继承 `@vben/types` 导出的 [AuditResult](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/types/src/audit.ts)。字段与[后端审计返回基类](../../backend/core/index.md#审计返回基类)同名、平铺，类型均为 `null | string`。空值按页面约定留白。

```ts
import type { AuditResult } from '@vben/types';

export interface ExampleRow extends AuditResult {
  id: string;
  name: string;
}
```

新增、修改请求独立定义或用 `Pick` 明确选取可写字段。避免将整行或详情直接作为请求体，参见[用户管理](../../../admin/rights/sys-user.md#列表与详情)。

## 路由常量

共享常量由 `@vben/constants` 统一导出，包括 `@vben-core/shared/constants` 下的基础常量。登录路由使用 `LOGIN_PATH`，应用内跳转和守卫应引用同一个值。

```ts
import { LOGIN_PATH } from '@vben/constants';
```

## 表单副本与变更检查

`@vben/utils` 导出共用工具函数以及基础层的缓存、颜色和通用工具。对象比较可用 `isEqual`，需要复制嵌套数据时可以使用 `cloneDeep`。

```ts
import { cloneDeep, isEqual } from '@vben/utils';
```

编辑嵌套数据时，可以用 `cloneDeep` 创建初值副本，保存前用 `isEqual` 比较是否有变化。提交时仍按接口契约选择可编辑字段。

## 组合式函数与样式

`@vben/hooks` 提供跨应用的 Vue 组合式函数，也导出 `@vben-core/composables` 中的公用能力。组件样式需要统一命名时，可以使用 `useNamespace`。

```ts
import { useNamespace } from '@vben/hooks';
```

`@vben/styles` 汇集应用共享样式与 `@vben-core/design` 基础样式。先在应用入口确认已加载的样式，再按使用的组件库选择子路径。

### ECWMS 列表交互

以下组合式函数由 ECWMS 在 `src/hooks` 维护。

| 用途 | 使用方式 |
| --- | --- |
| 分页表格 | `usePageQuery` 传入页码、筛选条件和取消信号，只有最新查询能提交结果。 |
| 组织与角色树 | `useTreeQuery` 负责加载和恢复展开状态，页面用 `buildTreeNodes` 指定节点名称、主键与匹配规则。 |
| 头像和文件缩略图 | `useListImage` 在行首次可见时读取图片。文件变化或组件卸载会取消请求、释放本行创建的临时地址。 |

图片加载器共用 `loadListImage` 的四个并发名额。本人头像由登录上下文管理，列表组件只借用地址。接入步骤见[刷新管理列表](/ecwms/development/#刷新管理列表)。

```ts
import '@vben/styles';
```

在应用启动入口统一引入基础样式，再加载组件库适配样式。具体加载顺序见[框架接入](../architecture/integration.md)。
