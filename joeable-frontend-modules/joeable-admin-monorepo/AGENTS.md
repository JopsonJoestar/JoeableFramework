# Joeable 管理前端工作区

本文件适用于 `joeable-frontend-modules/joeable-admin-monorepo/` 下的应用、公共包和工程工具。以下路径和 pnpm 命令均以本目录为起点。

## 框架和工程保护范围

未经用户对具体变更的明确授权，禁止新增、修改、删除或移动以下目录及其全部内容。

- `packages/@core/`
- `packages/effects/` 下的 `access/`、`common-ui/`、`layouts/`、`plugins/`、`request/`
- `packages/` 下的 `locales/`、`preferences/`、`stores/`
- `internal/`、`scripts/`

若应用层无法满足需求，说明需要调整的受保护目录及对其他使用方的影响。开发业务页面的授权不包含修改框架。

## 功能归属

先按职责定位，再按[前端编码规范](../../.agents/skills/joeable-coding-guide/references/frontend.md#代码归属与导入)核对公开导入路径和[应用组装入口](apps/ecwms/src/application.ts)。注意区分公共业务包 `packages/business/core/` 和受保护的框架目录 `packages/@core/`。

| 功能 | 维护位置 |
| --- | --- |
| ECWMS 专用页面、路由、接口、状态、配置覆盖及单据打印条件和参数 | `apps/ecwms/` |
| 应用启动、登录会话、路由权限、请求与表单适配 | [`@joeable/core`](packages/business/core/package.json) |
| 用户、组织、角色授权、权限身份、资源、字典、文件和日志管理 | [`@joeable/admin`](packages/business/admin/package.json) |
| 报表中心、设计器、通用预览和打印入口 | [`@joeable/designer`](packages/business/designer/package.json) |
| Joeable 公共界面组件 | [`@joeable/ui`](packages/effects/joeable/package.json) |
| 工具函数、类型、常量 | `packages/utils/`、`packages/types/`、`packages/constants/` |
| 图标、样式、Vue 组合式函数 | `packages/icons/`、`packages/styles/`、`packages/effects/hooks/` |

ECWMS 业务翻译放在 `apps/ecwms/src/locales/langs/`，偏好通过 `apps/ecwms/src/preferences.ts` 覆盖。有明确的跨应用复用需求时才扩展共享目录。独立业务包按 [pnpm-workspace.yaml](pnpm-workspace.yaml) 的 `packages/business/*` 约定组织，通过包的公开入口导出，保持已有接口和框架默认行为。

## 开发与验证

- [本地开发](../../joeable-document-modules/joeable-coding-document/src/framework/frontend/architecture/index.md#本地开发)使用 `pnpm run dev:ecwms`。页面流程和岗位操作见[业务文档](../../joeable-document-modules/joeable-business-document/src/index.md)。
- 按[前端与联动](../../.agents/skills/joeable-coding-guide/references/test.md#前端与联动)对受影响路径执行静态检查。`pnpm run format` 会在整个工作区自动修复文件，局部检查时避免使用。
- 改动源码、组件、样式或测试时，按[检查与构建](../../joeable-document-modules/joeable-coding-document/src/framework/frontend/architecture/index.md#检查与构建)执行 `pnpm run check:type` 和 `pnpm run test:ecwms`。后者只指定 ECWMS 和三个公共业务包的测试路径。改动 `@joeable/ui` 时还要检查 `packages/effects/joeable/` 及实际使用方。
- 影响构建时执行 `pnpm run build:ecwms`。交互、权限、路由或视觉变化按验证规范做浏览器验收。
