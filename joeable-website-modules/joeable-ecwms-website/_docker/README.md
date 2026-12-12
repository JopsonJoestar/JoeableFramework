# Admin Website Docker 运行与测试

`compose.yml` 提供本地 Website、MySQL、Redis 和供单独联调的临时 MySQL。两套 MySQL 实例使用的库名都是 `joeable_admin`。

## 打包并启动

在仓库根目录使用 JDK 21 打包。

```powershell
mvn -B -pl ':joeable-ecwms-website' -am package
Set-Location 'joeable-website-modules/joeable-ecwms-website/_docker'
docker compose config --quiet
docker compose up -d --build
```

Compose 使用 `docker` Profile 启动 Website，HTTP 地址为 `127.0.0.1:18081`，Redis 本地调试地址为 `127.0.0.1:16379`。Website 启动后，可用以下接口确认应用已连到运行库。 [Docker 应用配置](../src/main/resources/application-docker.yml)

```powershell
Invoke-RestMethod 'http://127.0.0.1:18081/rights/sys-user/page?page=1&pageSize=1'
```

Website 等待 MySQL 和 Redis 就绪，通过 `mysql:3306/joeable_admin` 连接 MySQL，通过 `redis:6379` 连接 Redis。MySQL 首次使用空数据卷时运行 Admin 建表脚本，并创建 Compose 配置中的本地示例账号。沿用已有数据卷时，在 `application-docker.yml` 填写该数据库已有的账号和密码，再打包启动。MySQL 和 Redis 各自使用 `mysql-data` 和 `redis-data` 卷，日志和上传文件使用 `website-logs` 和 `website-uploads` 卷。

## 本机运行 JAR

`application.yml` 默认启用 `dev`。本机 JAR 默认连接 `127.0.0.1:3306/joeable_admin` 和 `127.0.0.1:6379`，连接信息在 `application-dev.yml` 中配置。 [本机应用配置](../src/main/resources/application-dev.yml)

使用 JDK 21 从仓库根目录启动，默认监听 `127.0.0.1:8080`。

```powershell
java -jar 'joeable-website-modules/joeable-ecwms-website/target/joeable-ecwms-website-1.0.0.jar'
```

## 发布运行

在发布目录的 `config/application-prd.yml` 中填写实际的监听地址、MySQL 和 Redis 连接信息。可从 `application-prd.yml` 模板复制配置结构。 [发布配置模板](../src/main/resources/application-prd.yml)

使用 JDK 21 从发布目录执行。

```powershell
java -jar './joeable-ecwms-website-1.0.0.jar' --spring.profiles.active=prd --spring.config.additional-location=file:./config/application-prd.yml
```

## 日志、重建与停止

以下命令在 `_docker` 中运行。

```powershell
docker compose ps
docker compose logs -f website
```

源码更新后，从仓库根目录重新打包，再在 `_docker` 中执行 `docker compose up -d --build website`。Dockerfile 复制 `target/joeable-ecwms-website-1.0.0.jar`。调整 Maven 项目版本时，同步更新 Dockerfile 中的 JAR 路径。

`docker compose down` 停止运行环境并保留命名卷。再次启动时读取同一份运行数据。

## 部署后验收

按[打包步骤](#打包并启动)生成 JAR。在 `_docker` 下为验收创建独立的 Compose 项目和数据卷。本例使用固定 HTTP 端口 `18081` 和 Redis 调试端口 `16379`，执行前确认端口空闲。

```powershell
$joeableAdminVerifyProject = 'joeable-admin-verify-' + [Guid]::NewGuid().ToString('N').Substring(0, 8)
docker compose -p $joeableAdminVerifyProject up -d --build --wait website mysql redis
```

Website 就绪后，先通过分页接口确认连库，再用实际接口执行本次业务用例并核对响应和持久化结果。

登录验收需要测试用户和有效的组织、角色及权限身份。通过登录接口获取令牌或确认权限身份，再调用登出与账号停用并核对 Redis 会话。 [系统登录接口](../../../joeable-logical-modules/joeable-logical-admin/_document/sys-login.md#http-接口)

```powershell
Invoke-RestMethod 'http://127.0.0.1:18081/rights/sys-user/page?page=1&pageSize=1'
```

可用以下命令检查 Redis 服务的认证连接。

```powershell
docker compose -p $joeableAdminVerifyProject exec -T redis redis-cli --no-auth-warning -a joeable-local-redis ping
```

验收完成后，使用本次的项目名清理容器和验收数据卷。

```powershell
docker compose -p $joeableAdminVerifyProject down --volumes
```

## 单独联调 MySQL

在 `_docker` 下启动临时 MySQL，使用 Compose 中的本地示例账号连接 `127.0.0.1:13306/joeable_admin`。该实例从 Admin 建表脚本初始化，数据存放在临时内存文件系统。

```powershell
docker compose -p joeable-admin-mysql-it up -d --wait mysql-it
```

联调结束后停止该实例。

```powershell
docker compose -p joeable-admin-mysql-it --profile it down
```
