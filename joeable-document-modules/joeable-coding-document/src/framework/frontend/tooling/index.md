# 构建与命令行工具

在前端工作区根目录执行以下命令。使用前先完成[依赖安装](../architecture/index.md#本地开发)。直接开发 ECWMS 时，使用带有应用名称的命令即可。

| 任务 | 命令 | 结果 |
| --- | --- | --- |
| 开发 ECWMS | `pnpm run dev:ecwms` | 启动应用的 Vite 服务 |
| 检查类型 | `pnpm run check:type` | 运行工作区的类型检查 |
| 验证应用行为 | `pnpm run test:unit apps/ecwms/` | 运行目标应用的单元测试 |
| 生成发布资源 | `pnpm run build:ecwms` | 输出至 `apps/ecwms/dist/` |
| 选择要预览的包 | `pnpm run preview` | 运行所选包的预览脚本 |

## 限制并发

内存紧张时，可以先限制工作区并行任务数，再分别运行构建、单元测试和类型检查。在前端工作区打开一个临时 PowerShell 窗口，逐条执行以下命令，遇到失败时先查看该命令的输出。

```powershell
$env:TURBO_CONCURRENCY = '2'
$env:RAYON_NUM_THREADS = '3'
$env:GOMAXPROCS = '3'
pnpm run build:ecwms
pnpm run test:unit --maxWorkers=2
pnpm run check:type
```

Turbo 同时执行至多两个工作区任务。后两项环境变量分别限制使用 Rayon 和 Go 运行时的构建工具的并行度。Vitest 用 `--maxWorkers=2` 单独控制测试并发，仍会运行整个工作区的测试。关闭临时窗口后，这些设置随进程结束。

核对构建时，检查 Turbo 汇总中的成功任务数、缓存命中数和 `apps/ecwms/dist/index.html`。需要重新执行任务时，在该窗口设置 `$env:TURBO_FORCE = 'true'` 后再构建。若通过 Maven 打包，在同一窗口返回仓库根目录执行打包命令即可继承并发设置。

## Turbo Run 选择应用

在前端工作区根目录使用 `@vben/turbo-run` 选择要执行脚本的包。工具已经通过 `workspace:*` 接入，源码位于 `scripts/turbo-run/`。

```powershell
pnpm run dev
```

这条命令调用 `turbo-run dev`。工具读取工作区中各包的 `package.json`，筛选定义了 `dev` 脚本的包。只有一个匹配项时直接运行，多个匹配项时从列表中选择一个。取消选择会退出，未找到匹配项时会提示 `No app found`。

通用形式为 `pnpm exec turbo-run <脚本名>`。例如 `pnpm run preview` 调用 `turbo-run preview`，选择目标后通过 `pnpm --filter=<包名> run preview` 执行。先确认目标包声明了相应脚本，并按脚本要求准备产物。

## VSH 工作区检查

`@vben/vsh` 是前端工作区的 Node.js 命令行工具，源码在 `scripts/vsh/`。工作区通过 `workspace:*` 使用本地版本，完成[依赖安装](../architecture/index.md#本地开发)后即可在工作区根目录调用。

| 工作区命令 | 调用的 VSH 命令 | 用途 |
| --- | --- | --- |
| `pnpm run check:dep` | `vsh check-dep` | 查找未使用的依赖 |
| `pnpm run check:circular` | `vsh check-circular` | 检查循环依赖 |
| `pnpm run publint` | `vsh publint` | 检查包发布配置 |
| `pnpm run lint` | `vsh lint` | 运行项目代码检查 |
| `pnpm run format` | `vsh lint --format` | 格式化文件，会修改工作区 |

通过 `pnpm exec vsh --help` 查看可用的命令。需要管理编辑器工作区时，先用 `pnpm exec vsh code-workspace --help` 核对选项。

## 启动加载画面

Vite 配置中的 `inject-app-loading` 插件在应用挂载前显示加载画面。核对加载效果时，检查 `injectAppLoading` 和应用的 `VITE_INJECT_APP_LOADING` 配置，并使用构建后的 HTML 验证。

前端单独构建适合检查页面产物。正式交付按 [Website 打包流程](../../../ecwms/deployment/index.md#一体化打包)将前端资源和接口放入同一个 JAR。
