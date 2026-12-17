# ECWMS 前端工作区

以下路径相对于本目录。先按使用范围选择目录，再按[前端编码规范](../../.agents/skills/joeable-coding-guide/references/frontend.md)实现。环境和命令见[前端工程](../../joeable-document-modules/joeable-coding-document/src/framework/frontend/architecture/index.md)，业务操作见[业务文档](../../joeable-document-modules/joeable-business-document/src/index.md)。

## ECWMS 专用功能

页面、路由、接口、状态和配置覆盖放在 `apps/ecwms/`。业务翻译放在 `apps/ecwms/src/locales/langs/`，偏好通过 `apps/ecwms/src/preferences.ts` 覆盖。

## 跨应用共享

有明确的跨应用复用需求时，按现有职责扩展下列目录。通过包的公开入口导出，保持已有接口和框架默认行为。

| 共享内容 | 目录 |
| --- | --- |
| 工具函数、类型、常量 | `packages/utils/`、`packages/types/`、`packages/constants/` |
| 图标、样式 | `packages/icons/`、`packages/styles/` |
| Vue 组合式函数 | `packages/effects/hooks/` |
| 独立业务包 | 按 [pnpm-workspace.yaml](pnpm-workspace.yaml) 的 `packages/business/*` 约定组织 |

## 框架和工程保护范围

未经用户对具体变更的明确授权，禁止新增、修改、删除或移动以下目录及其全部内容。

- `packages/@core/`
- `packages/effects/` 下的 `access/`、`common-ui/`、`layouts/`、`plugins/`、`request/`
- `packages/` 下的 `locales/`、`preferences/`、`stores/`
- `internal/`、`scripts/`

若应用层无法满足需求，说明需要调整的受保护目录及对其他使用方的影响。开发业务页面的授权不包含修改框架。
