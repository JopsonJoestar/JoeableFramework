# 一体化打包与部署

交付 ECWMS 时，Maven 将前端资源和业务接口打入同一个可执行 JAR。运行机需要 Java 21、运行配置、MySQL 和 Redis。Node.js 和 pnpm 用于构建阶段。

## 一体化打包

构建机安装 JDK 21、Maven 和[前端工作区](../../framework/frontend/architecture/index.md#本地开发)指定的 Node.js、pnpm。在仓库根目录执行。

```powershell
mvn -B -pl ':joeable-ecwms-website' -am clean package
```

Website 在 `prepare-package` 阶段按锁文件安装依赖、运行 `pnpm run build:ecwms`，将页面、运行配置和带哈希的资源同步至 JAR 的 `BOOT-INF/classes/static/`。构建失败会中止打包。`mvn test` 不触发前端构建。

## 检查产物

从仓库根目录查看 JAR 中的静态资源。应能找到首页、运行配置和带哈希的资源。

```powershell
$jarPath = 'joeable-website-modules/joeable-ecwms-website/target/joeable-ecwms-website-1.0.0.jar'
jar tf $jarPath | Select-String '^BOOT-INF/classes/static/(index\.html|_app-config-|assets/)' | Select-Object -First 15
```

如果打包在前端阶段失败，先检查[工作区工具版本](../../framework/frontend/architecture/index.md#本地开发)和锁文件，再在前端工作区运行 `pnpm run build:ecwms` 定位错误。

## 首次接入

新库先执行 [Admin 建表脚本](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/_database/joeable-admin-schema.sql)。本地开发可在空库继续执行 [Admin 基础数据脚本](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/_database/joeable-admin-init-data.sql)，使用 `joeable` 登录。再执行 [ECWMS 完整建表脚本](../database/index.md#使用建表脚本)。本地 Compose 在空卷上按[首装顺序](./docker.md#首个管理员)执行三份脚本。已有库先做[结构检查](./docker.md#base-data)。直接启动 JAR 不会执行 SQL。

正式环境由部署方使用独立口令预置[首个管理员](./docker.md#首个管理员)。启动后使用实际监听地址，按[系统登录接口](../../admin/system/sys-login.md#http-接口)登录并验证用户分页。

## 本机运行 JAR

[默认配置](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-website-modules/joeable-ecwms-website/src/main/resources/application.yml) 启用 `dev`。按[本机配置](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-website-modules/joeable-ecwms-website/src/main/resources/application-dev.yml)准备 MySQL 和 Redis。默认连接 `127.0.0.1:3306/joeable_admin` 和 `127.0.0.1:6379`。

从仓库根目录启动，默认入口为 [ECWMS 首页](http://127.0.0.1:8080/)。

```powershell
java -jar 'joeable-website-modules/joeable-ecwms-website/target/joeable-ecwms-website-1.0.0.jar'
```

## 部署选择

- 使用外部数据库和 Redis 时，按[运行配置](../configuration/index.md#正式环境运行)提供 `prd` 配置，核对反向代理对路径和请求头的处理。
- 需要在本机启动完整环境时，按 [Docker 部署](./docker.md)准备数据卷和端口。

启动后按[部署后验收](./docker.md#部署后验收)检查同源访问、登录、菜单及授权。
