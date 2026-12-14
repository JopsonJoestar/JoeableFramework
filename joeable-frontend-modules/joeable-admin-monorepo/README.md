# Joeable Admin 前端

JoeableFramework 的后台前端，采用 Vben Admin 的 Antdv Next 应用。

## 目录说明

```text
.
├── apps/                  # 应用
│   └── ecwms/             # ECWMS 后台应用
│       ├── public/        # 静态资源
│       ├── src/           # 应用源码
│       │   ├── adapter/   # Vben 组件、表单和表格适配
│       │   ├── api/       # 后端接口和请求配置
│       │   ├── hooks/     # 应用内复用的 Vue 组合式函数
│       │   ├── layouts/   # 应用布局
│       │   ├── locales/   # 应用翻译和语言配置
│       │   ├── resources/ # 内置资源配置
│       │   ├── router/    # 路由和导航守卫
│       │   ├── services/  # 字典数据源等应用服务
│       │   ├── store/     # 应用状态
│       │   ├── utils/     # 应用工具函数
│       │   └── views/     # 应用页面
│       └── tests/         # 应用业务测试
├── internal/              # 共用工程配置与工具
│   ├── lint-configs/      # 代码检查和格式化配置
│   ├── node-utils/        # Node.js 工程工具
│   ├── tailwind-config/   # Tailwind CSS 配置
│   ├── tsconfig/          # TypeScript 配置
│   └── vite-config/       # Vite 配置
├── packages/              # 框架和跨应用共享包
│   ├── @core/             # 核心 SDK 和基础 UI 组件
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

## 本地开发

使用 Node.js `24.16.0` 和 pnpm `11.16.0`。在本目录通过 PowerShell 7 安装依赖。安装期间临时设定 `CI=true`，跳过外层 Git 仓库的钩子安装。

```powershell
$previousCi = $env:CI
try {
    $env:CI = 'true'
    pnpm install --frozen-lockfile
} finally {
    $env:CI = $previousCi
}
```

```powershell
pnpm run dev:ecwms
```

默认开发端口为 `5999`。 [本地开发地址](http://localhost:5999)

开发环境使用同源 `/api`。开发代理默认转发至 `http://127.0.0.1:8080`，自动移除 `/api` 前缀。使用 [Docker Website](../../joeable-website-modules/joeable-ecwms-website/_docker/README.md) 时，在 `apps/ecwms/.env.development.local` 设置 `VITE_API_PROXY_TARGET=http://127.0.0.1:18081`，再启动前端。

生产环境使用 [Website 一体化打包](../../joeable-website-modules/joeable-ecwms-website/_document/run.md#一体化打包)，页面直接请求同源的后端路径。使用已分配有效身份的账号登录，多身份账号选择组织和角色后进入工作台。详见[系统登录](../../joeable-logical-modules/joeable-logical-admin/_document/sys-login.md)。

## 检查与构建

```powershell
pnpm run check:type
pnpm run test:unit apps/ecwms/
pnpm run build:ecwms
```

构建目录为 `apps/ecwms/dist/`。发布时 Maven 自动构建并打入 Website JAR，无需单独发布前端文件。
