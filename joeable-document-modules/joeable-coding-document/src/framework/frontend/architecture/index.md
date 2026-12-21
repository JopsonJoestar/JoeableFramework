# 前端架构与开发环境

前端工作区位于 `joeable-frontend-modules/joeable-admin-monorepo/`。ECWMS 使用 Vue 3、TypeScript、Vben Admin 和 Antdv Next。日常页面开发从 `apps/ecwms/` 开始，公共组件通过工作区包的公开入口使用。

## 本地开发

[工作区](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/package.json)声明的 Node.js 范围为 `^22.18.0 || ^24.12.0`，`.node-version` 指定 24.16.0。先从仓库根目录进入前端工作区，核对这里实际使用的 pnpm 版本为 11.16.0。

```powershell
Set-Location joeable-frontend-modules/joeable-admin-monorepo
node --version
pnpm --version
```

在 PowerShell 7 中按锁文件安装全部工作区依赖。安装期间临时设定 `CI=true`，跳过外层 Git 仓库的钩子安装。

```powershell
$previousCi = $env:CI
try {
    $env:CI = 'true'
    pnpm install --frozen-lockfile
} finally {
    $env:CI = $previousCi
}
```

安装会执行工作区包的 `stub` 脚本。看到本地包入口缺失时，先核对安装日志和 `pnpm-workspace.yaml`，确认命令在工作区根目录执行。锁文件与清单不一致时，核对二者是否来自同一次交付。

先启动后端服务。Vite 默认将 `/api` 转发到 `http://127.0.0.1:8080` 并移除该前缀。若使用 [Docker Website](../../../ecwms/deployment/docker.md)，请在 `apps/ecwms/.env.development.local` 设置以下地址。

```dotenv
VITE_API_PROXY_TARGET=http://127.0.0.1:18081
```

```powershell
pnpm run dev:ecwms
```

打开 `http://localhost:5999/`，使用具备有效身份的账号登录。若能打开登录页但提交后请求失败，核对实际启动的 Website 端口及开发代理目标，修改环境文件后重启 Vite。

## 目录说明

先找到应用入口和配置，再按业务对象查找页面与接口。以下路径相对于前端工作区。

```text
.
├── apps/                  # 应用
│   └── ecwms/             # ECWMS 后台应用
│       ├── public/        # 静态资源
│       ├── src/           # 应用源码
│       │   ├── application.ts  # 登录品牌、模块、菜单与语言包组装
│       │   ├── api/            # 仓储业务接口
│       │   ├── components/     # 仓储资料等业务选择器
│       │   ├── locales/        # 应用翻译
│       │   ├── resources/      # 仓储与手持端内置资源
│       │   ├── router/         # 工作台等本地路由
│       │   ├── services/       # 仓储操作后刷新统计
│       │   └── views/          # 工作台和仓储业务页面
│       └── tests/         # 应用业务测试
├── internal/              # 共用工程配置与工具
│   ├── lint-configs/      # 代码检查和格式化配置
│   ├── node-utils/        # Node.js 工程工具
│   ├── tailwind-config/   # Tailwind CSS 配置
│   ├── tsconfig/          # TypeScript 配置
│   └── vite-config/       # Vite 配置
├── packages/              # 框架和跨应用共享包
│   ├── @core/             # 核心 SDK 和基础 UI 组件
│   ├── business/
│   │   ├── core/          # 应用启动、认证、布局、权限、请求及适配器
│   │   ├── admin/         # 权限管理、字典、文件及日志
│   │   └── designer/      # 报表管理、设计器、预览及打印
│   ├── constants/         # 共享常量
│   ├── effects/           # 权限、通用组件、布局、请求、插件和 hooks
│   ├── icons/             # 共享图标
│   ├── locales/           # 框架语言包与国际化加载
│   ├── preferences/       # 框架偏好设置与应用覆盖接口
│   ├── stores/            # 会话、用户和标签页等共用状态
│   ├── styles/            # 共用样式和组件库样式适配
│   ├── types/             # 共享类型定义
│   └── utils/             # 共享工具函数
├── scripts/               # 工作区命令工具
│   ├── turbo-run/         # Turbo 任务运行入口
│   └── vsh/               # 代码检查和工作区维护命令
├── package.json           # 工作区脚本与依赖配置
├── pnpm-lock.yaml         # 依赖版本锁定
├── pnpm-workspace.yaml    # 工作区包范围和共享依赖版本
└── turbo.json             # 任务编排、缓存和构建产物配置
```

## 从任务定位代码

| 任务 | 入口 |
| --- | --- |
| 了解启动顺序、偏好和路由 | [应用初始化与框架接入](./integration.md) |
| 增加一张可搜索的管理列表 | [数据表格](../components/vxe-table.md) |
| 注册动态菜单与按钮 | [动态菜单与内置资源](../../../ecwms/development/resources.md) |
| 使用已有导出或工具函数 | [公共包与组合式函数](../packages/index.md) |

## 检查与构建

```powershell
pnpm run check:type
pnpm run test:ecwms
pnpm run build:ecwms
```

构建目录为 `apps/ecwms/dist/`。发布时 Maven 自动构建并打入 Website JAR，无需单独发布前端文件。

以上命令依次执行类型检查、ECWMS 和公共业务包的单元测试及 ECWMS 生产构建。其他工作区检查参阅[构建与命令行工具](../tooling/index.md)。
