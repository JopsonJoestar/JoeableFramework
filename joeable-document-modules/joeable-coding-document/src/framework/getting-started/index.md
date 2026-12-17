# 快速开始

以下步骤从完整源码启动 ECWMS。只需在自己的应用中使用某个 Starter 时，可直接按[依赖管理与模块接入](./starter.md)安装构件。除非另有说明，命令都在含 `pom.xml` 的仓库根目录执行。

## 准备环境

| 目标 | 环境 |
| --- | --- |
| 构建 Java 模块 | JDK 21、Maven，设置 `JAVA_HOME` |
| 构建应用页面 | [前端工作区](../frontend/architecture/index.md#本地开发)指定的 Node.js 与 pnpm |
| 运行本机一体化环境 | 上述工具、PowerShell 7.4+ 与可用的本机 Docker 引擎 |

## 检查 Node.js 和 Docker

```powershell
node --version
docker compose version
docker info --format '{{.ServerVersion}}'
```

首次构建需要能取得 Maven 依赖、前端依赖及容器镜像。使用本机 Docker 引擎，并提前向维护者取得测试账号的登录方式。

## 验证后端环境

```powershell
mvn --version
mvn -B -pl :joeable-starter-core -am verify
```

确认 Maven 使用 Java 21，并在输出中找到 `BUILD SUCCESS`。这一步只构建 Core 及所需的上游模块。需要在启动前单独验证完整打包链时，执行 `mvn -B clean verify`，检查 `joeable-website-modules/joeable-ecwms-website/target/` 下的可执行 JAR。启动脚本会自行打包，日常运行可直接进入下一步。

## 启动 ECWMS

每个 Website 工程维护自己的 Docker 配置和启动脚本。ECWMS 的本地开发和真实集成验收共用同一套服务。首次启动时，先打开本机 Docker 引擎，在仓库根目录执行以下脚本。

```powershell
./joeable-website-modules/joeable-ecwms-website/_docker/start-local.ps1
```

1. 等待脚本报告就绪，访问输出的 Website 地址，默认是 `http://localhost:18081/`。
2. 按[首个管理员](../../ecwms/deployment/docker.md#首个管理员)确认初始化状态。已有数据卷会保留原数据。
3. 登录后核对工作台上的组织和角色。首次配置可在业务文档的「ECWMS → 系统初始化与交付检查」中按步骤导入菜单。

首次运行会构建前端和 Website，并在空数据卷中初始化数据库。服务健康且代码未变时，直接使用已有入口。应用变化后按[构建与启动](../../ecwms/deployment/docker.md#构建与启动)更新，已有数据继续保留。

若只出现工作台，请先确认是否导入资源并授予角色。首页无法访问时，按[部署后验收](../../ecwms/deployment/docker.md#部署后验收)检查服务和端口。

## 开发与验证

- 修改页面时，按[应用开发指南](../../ecwms/development/index.md)连接本机 Website，再启动前端开发服务器。
- 编写管理功能时，先跟随[用户管理示例](./feature.md)，核对一个操作从页面到数据库的完整路径。
- 只运行 Website 及上游模块常规测试时，执行 `mvn -B -pl :joeable-ecwms-website -am test`。前端打包在 `prepare-package` 阶段执行。
