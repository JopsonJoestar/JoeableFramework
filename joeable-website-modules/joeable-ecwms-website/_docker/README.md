# ECWMS Website Docker 部署

## 环境要求

使用 PowerShell 7.4+、JDK 21（设置 `JAVA_HOME`）、Maven、[工作区指定的 Node.js 和 pnpm](../../../joeable-frontend-modules/joeable-admin-monorepo/README.md#本地开发)，以及支持 `up --wait` 的 Docker Compose。下文面向本机 Docker Desktop。直接运行 JAR 或配置正式环境见 [Website 运行说明](../_document/run.md)。

## 服务组成

[compose.yml](compose.yml) 默认启动以下三个服务。Website 使用 [docker 配置](../src/main/resources/application-docker.yml)，通过容器网络连接 `mysql:3306` 和 `redis:6379`。

| 服务 | 版本 | 宿主机入口 | 数据卷 |
| --- | --- | --- | --- |
| Website | 一体化 JAR，JRE 21 | [ECWMS 首页](http://localhost:18081/) | `website-logs`、`website-uploads` |
| MySQL | 8.4.9 | 仅容器网络 | `mysql-data` |
| Redis | 7.4.12-alpine | `127.0.0.1:16379` | `redis-data` |

## 构建与启动

启动本机 Docker 后，在仓库根目录执行。

```powershell
./joeable-website-modules/joeable-ecwms-website/_docker/start-local.ps1
```

[启动脚本](start-local.ps1) 校验本地引擎、端口和配置，执行 Maven 干净打包并等待 MySQL 和 Redis 健康。MySQL 首次使用空卷时在 `joeable_admin` 库执行 [Admin 建表脚本](../../../joeable-logical-modules/joeable-logical-admin/_database/joeable-admin-schema.sql)。已有卷保留原数据。

完成空库初始化后，[Dockerfile](Dockerfile) 从 Website 的 `target` 复制唯一的可执行 JAR。容器启动后检查首页 HTML 中的应用挂载点。浏览器直接访问 [http://localhost:18081/](http://localhost:18081/)，无需启动 Vite 或配置网关。更新版本时重新执行同一命令，沿用 `joeable-admin-local` 的持久化卷。

## 首个管理员

仅本地启动脚本会在空库中创建 `admin`、默认公司（`001`）、超级管理员角色及全部数据权限身份。密码随机生成，使用本次打包的 Spring Security 编码。启动时只显示当前用户私有密码文件的路径，Windows 下位于 `%LOCALAPPDATA%\Joeable\ECWMS\admin-*.txt`。请妥善保存。已有数据时跳过初始化，重启不会更改密码。

首次登录后，在「超管运维 → 资源管理」导入内置权限管理 JSON，在「超管运维 → 字典管理」同步系统字典。操作说明见 [ECWMS 初始配置](../../../joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/README.md#初始配置)。

直接启动 JAR 或单独执行 Compose 命令不会预置登录账号。正式环境由部署方完成以下步骤。Compose 中的 MySQL 账号仅用于连接数据库。

1. 由部署方预置有效组织和编码为 `ADMINISTRATOR` 的角色。
2. 按[用户写入规则](../../../joeable-logical-modules/joeable-logical-admin/_document/sys-user.md#写入规则)创建登录账号。用应用的 `PasswordEncoder` 编码口令，将完整散列写入 `sys_user.sys_user_pwd`。
3. 用 `sys_rights` 关联用户、组织和角色，配置数据范围。确保相关记录均已启用且未删除。普通角色按[账号接口权限码](../../../joeable-logical-modules/joeable-logical-admin/_document/sys-user.md#接口契约)逐项授权。

## 常用命令

在本目录执行。停止服务时保留数据卷。

| 操作 | 命令 |
| --- | --- |
| 查看服务状态 | `docker compose ps` |
| 跟踪应用日志 | `docker compose logs -f website` |
| 已有新 JAR 时更新 Website | `docker compose up -d --build --wait website` |
| 停止并保留数据卷 | `docker compose down` |

## 部署后验收

检查首页、登录和页面刷新，确认运行配置与 `/assets/` 请求均返回对应文件。匿名请求业务接口应收到业务码 `4001`。

在当前部署环境中，按[登录接口](../../../joeable-logical-modules/joeable-logical-admin/_document/sys-login.md#http-接口)登录，携带 `Authorization: Bearer <accessToken>` 请求 `GET /rights/sys-user/page?page=1&pageSize=10`，确认管理员可正常查询。

独立验收时，使用单独的 Compose 项目名和数据卷，确认宿主机端口空闲。验收人员按需准备账号、权限身份和角色授权。

标准响应的 HTTP 状态均为 `200`。验收时同时核对业务码和返回数据。

| 验收场景 | 预期结果 |
| --- | --- |
| 匿名访问用户分页 | `4001` |
| 仅有一个有效身份的管理员登录 | `0`，返回 `accessToken` |
| 普通用户访问已授权的接口 | `0` |
| 普通用户访问未授权的接口 | `4003` |
| 用户登录时有多个有效身份 | `0`，返回 `loginTicket` 和候选身份 |
| 登出后用原令牌访问用户分页 | `4001` |

## 单独联调 MySQL

- 启动临时实例用 `docker compose -p joeable-admin-mysql-it up -d --wait mysql-it`。连接地址为 `127.0.0.1:13306/joeable_admin`，数据存放在内存中。
- 联调结束后执行 `docker compose -p joeable-admin-mysql-it --profile it down`。
