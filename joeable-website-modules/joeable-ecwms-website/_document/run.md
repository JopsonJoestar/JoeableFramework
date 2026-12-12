# ECWMS Website 运行说明

使用 JDK 21 和 Maven 在仓库根目录打包。容器部署见 [Docker 部署](../_docker/README.md)。

```powershell
mvn -B -pl ':joeable-ecwms-website' -am package
```

## 本机运行 JAR

[默认配置](../src/main/resources/application.yml) 启用 `dev`。按[本机配置](../src/main/resources/application-dev.yml)准备 MySQL 和 Redis。默认连接 `127.0.0.1:3306/joeable_admin` 和 `127.0.0.1:6379`。

从仓库根目录启动，默认监听 `127.0.0.1:8080`。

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

## 首次接入

空库需要先执行 [Admin 建表脚本](../../../joeable-logical-modules/joeable-logical-admin/_database/joeable-admin-schema.sql)，并由部署方预置[首个管理员](../_docker/README.md#首个管理员)。启动后使用实际监听地址，按[系统登录接口](../../../joeable-logical-modules/joeable-logical-admin/_document/sys-login.md#http-接口)登录并验证用户分页。
