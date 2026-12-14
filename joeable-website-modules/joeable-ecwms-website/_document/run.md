# ECWMS Website 运行说明

## 一体化打包

构建机安装 JDK 21、Maven 和[前端工作区](../../../joeable-frontend-modules/joeable-admin-monorepo/README.md#本地开发)指定的 Node.js、pnpm。在仓库根目录执行。

```powershell
mvn -B -pl ':joeable-ecwms-website' -am clean package
```

Website 在 `prepare-package` 阶段按锁文件安装依赖、运行 `pnpm run build:ecwms`，将页面、运行配置和带哈希的资源同步至 JAR 的 `BOOT-INF/classes/static/`。构建失败会中止打包。`mvn test` 不触发前端构建。

运行环境只需要 Java 21、该 JAR、运行配置和 MySQL、Redis。需要在本机同时启动这些服务时，使用 [Docker 一键启动](../_docker/README.md#构建与启动)。

## 本机运行 JAR

[默认配置](../src/main/resources/application.yml) 启用 `dev`。按[本机配置](../src/main/resources/application-dev.yml)准备 MySQL 和 Redis。默认连接 `127.0.0.1:3306/joeable_admin` 和 `127.0.0.1:6379`。

从仓库根目录启动，默认入口为 [ECWMS 首页](http://127.0.0.1:8080/)。

```powershell
java -jar 'joeable-website-modules/joeable-ecwms-website/target/joeable-ecwms-website-1.0.0.jar'
```

## 正式环境运行

1. 将打包生成的 `joeable-website-modules/joeable-ecwms-website/target/joeable-ecwms-website-1.0.0.jar` 放入发布目录。
2. 参照 [prd 配置模板](../src/main/resources/application-prd.yml) 在发布目录创建 `config/application-prd.yml`。填写服务监听地址和端口、MySQL 连接及 Redis 连接信息。实际凭证由部署方管理。
3. 在发布目录执行以下命令，显式启用 `prd` 并加载外部配置。

```powershell
java -jar './joeable-ecwms-website-1.0.0.jar' --spring.profiles.active=prd --spring.config.additional-location=file:./config/application-prd.yml
```

## 页面和接口

应用部署在站点根路径。浏览器访问 `/` 后通过 Hash 路由进入登录页，生产页面直接请求同源的 `/system`、`/rights`、`/basedata` 等接口。若接入反向代理，保留请求路径和 `Authorization` 头。

Website 仅对 `/`、`/index.html`、`/favicon.ico`、`/_app-config-*.js`、`/assets/**` 的 GET、HEAD 请求开放静态访问。`/assets/` 专用于带哈希的构建资源，可长期缓存。首页和运行配置禁止缓存。业务接口沿用 Admin 认证。

## 首次接入

空库需要先执行 [Admin 建表脚本](../../../joeable-logical-modules/joeable-logical-admin/_database/joeable-admin-schema.sql)，并由部署方预置[首个管理员](../_docker/README.md#首个管理员)。启动后使用实际监听地址，按[系统登录接口](../../../joeable-logical-modules/joeable-logical-admin/_document/sys-login.md#http-接口)登录并验证用户分页。
