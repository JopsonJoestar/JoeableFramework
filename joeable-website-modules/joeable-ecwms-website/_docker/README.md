# ECWMS Website Docker 部署

## 环境要求

使用 JDK 21 和 Maven 打包，使用 Docker 和 Docker Compose 启动服务。下文命令适用于 PowerShell 7。直接运行 JAR 或配置正式环境见 [Website 运行说明](../_document/run.md)。

## 服务组成

[compose.yml](compose.yml) 默认启动以下三个服务。Website 使用 [docker 配置](../src/main/resources/application-docker.yml)，通过容器网络连接 `mysql:3306` 和 `redis:6379`。

| 服务 | 版本 | 宿主机入口 | 数据卷 |
| --- | --- | --- | --- |
| Website | 1.0.0，JRE 21 | `http://127.0.0.1:18081` | `website-logs`、`website-uploads` |
| MySQL | 8.4.9 | 仅容器网络 | `mysql-data` |
| Redis | 7.4.12-alpine | `127.0.0.1:16379` | `redis-data` |

## 构建与启动

在仓库根目录执行。后续 Docker 命令均在 `_docker` 目录执行。

```powershell
mvn -B -pl ':joeable-ecwms-website' -am package
Set-Location 'joeable-website-modules/joeable-ecwms-website/_docker'
docker compose config --quiet
docker compose up -d --build
```

[Dockerfile](Dockerfile) 复制 `target/joeable-ecwms-website-1.0.0.jar`。MySQL 首次使用空卷时在 `joeable_admin` 库执行 [Admin 建表脚本](../../../joeable-logical-modules/joeable-logical-admin/_database/joeable-admin-schema.sql)。已有卷保留原数据。

## 首个管理员

应用没有默认管理员或匿名开户入口。Compose 中的 MySQL 账号仅用于连接数据库。

1. 由部署方预置有效组织和编码为 `ADMINISTRATOR` 的角色。
2. 按[用户写入规则](../../../joeable-logical-modules/joeable-logical-admin/_document/sys-user.md#写入规则)创建登录账号。用应用的 `PasswordEncoder` 编码口令，将完整散列写入 `sys_user.sys_user_pwd`。
3. 用 `sys_rights` 关联用户、组织和角色，配置数据范围。确保相关记录均已启用且未删除。普通角色按[账号接口权限码](../../../joeable-logical-modules/joeable-logical-admin/_document/sys-user.md#接口契约)逐项授权。

## 常用命令

| 操作 | 命令 |
| --- | --- |
| 查看服务状态 | `docker compose ps` |
| 跟踪应用日志 | `docker compose logs -f website` |
| 重新打包后更新 Website | `docker compose up -d --build website` |
| 停止并保留数据卷 | `docker compose down` |

## 部署后验收

在当前部署环境中，按[登录接口](../../../joeable-logical-modules/joeable-logical-admin/_document/sys-login.md#http-接口)登录，携带 `Authorization: Bearer <accessToken>` 请求 `GET /rights/sys-user/page?page=1&pageSize=10`，确认管理员可正常查询。

独立验收时，使用单独的 Compose 项目名和数据卷，确认宿主机端口空闲。验收人员按需准备账号、权限身份和角色授权。

| 验收场景 | 预期结果 |
| --- | --- |
| 匿名访问用户分页 | `401 / 2000` |
| 仅有一个有效身份的管理员登录 | 返回 `accessToken` |
| 普通用户访问已授权的接口 | 请求成功 |
| 普通用户访问未授权的接口 | `403 / 2001` |
| 用户登录时有多个有效身份 | 返回 `loginTicket` 和候选身份 |
| 登出后用原令牌访问用户分页 | `401 / 2000` |

## 单独联调 MySQL

- 启动临时实例用 `docker compose -p joeable-admin-mysql-it up -d --wait mysql-it`。连接地址为 `127.0.0.1:13306/joeable_admin`，数据存放在内存中。
- 联调结束后执行 `docker compose -p joeable-admin-mysql-it --profile it down`。
