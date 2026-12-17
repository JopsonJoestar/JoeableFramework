# 文档工程维护

技术站和业务站各有首页、导航、主题及搜索索引。两个站点通过 pnpm 工作区统一管理依赖。在仓库的 `joeable-document-modules/` 目录使用 Node.js 24 和 pnpm 11.16.0。

## 在本地预览修改

```powershell
pnpm install --frozen-lockfile
pnpm dev:coding
```

技术站入口为 `http://localhost:5173/coding/`。另开终端执行 `pnpm dev:business`，业务站入口为 `http://localhost:5174/business/`。验证跨站切换时同时启动两个服务。

## 新增文章

1. 选择读者。接入、接口、实现与部署写入 `joeable-coding-document/src/`，业务规则、操作与验收写入 `joeable-business-document/src/`。
2. 为文章选择能表达任务的标题，使用相对链接指向相关步骤。修改标题或路径时，检查首页、其他文章和项目规范引用的锚点。
3. 在对应工程的 `.vitepress/sidebar/` 登记文章。顶栏由 `nav.ts` 管理，搜索与侧边栏匹配规则在 `config.mts`，外观及切换组件在 `theme/`。
4. Admin 的对应功能沿用相同的 `admin/领域/sys-功能.md` 路径，例如 `admin/rights/sys-user.md`。在两个站点分别核对标题和侧边栏，点击顶栏切换到对应文章。其他页面切换到另一站首页。

## 构建与预览

```powershell
pnpm build
pnpm preview
```

`pnpm build` 依次构建两个站点。单独构建时，只更新对应站点的目录。

| 站点 | 单独构建 | 入口文件 | 本地预览 |
| --- | --- | --- | --- |
| 技术文档 | `pnpm build:coding` | `dist/coding/index.html` | `http://localhost:4173/coding/` |
| 业务文档 | `pnpm build:business` | `dist/business/index.html` | `http://localhost:4173/business/` |

部署时将 `dist/` 作为静态站点根目录。根路径 `/` 不提供首页，也不设置默认跳转。静态站点只发布 `coding/` 和 `business/` 两个目录。

在 `/coding/` 和 `/business/` 下，目录请求读取各自的 `index.html`，无扩展名的文章请求需能解析同名 `.html` 文件。保留两个站点各自的资源路径，找不到文章时使用对应站点的 `404.html`。
