# Joeable Admin 前端

JoeableFramework 的后台前端，采用 Vben Admin 的 Antdv Next 应用。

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

开发和生产均使用同源 `/api`。登录和权限菜单由兼容的后端提供。

## 检查与构建

```powershell
pnpm run check:type
pnpm run build:ecwms
```

构建目录为 `apps/ecwms/dist/`，压缩包为 `apps/ecwms/dist.zip`。

## 许可证

[MIT 许可证](./LICENSE)
