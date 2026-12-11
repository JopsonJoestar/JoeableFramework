# ECWMS 前端工作区

以下路径均相对于前端工作区根目录。

## 框架和工程基础

未经用户对具体变更的明确授权，禁止新增、修改、删除或移动以下目录及其中的文件和子目录。

- `packages/@core/` 提供核心 SDK 和基础 UI。
- `packages/effects/` 下的 `access/`、`common-ui/`、`layouts/`、`plugins/` 和 `request/` 提供权限、通用界面、布局、插件集成和请求机制。
- `packages/` 下的 `locales/`、`preferences/` 和 `stores/` 提供框架国际化、偏好设置和全局状态。
- `internal/` 和 `scripts/` 存放工程配置、构建和命令工具。

## 跨应用共享

有明确的跨应用复用需求时，允许按现有包职责扩展以下目录。

| 目录 | 共享内容 |
| --- | --- |
| `packages/utils/` | 工具函数 |
| `packages/types/` | 类型定义 |
| `packages/constants/` | 常量 |
| `packages/icons/` | 图标 |
| `packages/styles/` | 样式 |
| `packages/effects/hooks/` | Vue 组合式函数 |

通过各包的公开入口导出共享内容，保持已有接口和框架默认行为。独立的跨应用业务包沿用 `pnpm-workspace.yaml` 的 `packages/business/*` 约定。

## ECWMS 应用开发

将 ECWMS 专用的页面、路由、接口、状态、业务翻译和配置覆盖放在 `apps/ecwms/` 内。业务翻译使用应用内的 `src/locales/langs/`，偏好设置使用 `src/preferences.ts` 的覆盖入口。
