# 应用配置与运行环境

先选择 Spring Profile，再核对依赖服务的地址。开发代理、容器内的服务端口和浏览器访问的宿主机端口各有用途。

## 选择运行环境

| Profile | Website | 依赖服务 |
| --- | --- | --- |
| [dev](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-website-modules/joeable-ecwms-website/src/main/resources/application-dev.yml) | 默认启用，监听端口 `8080` | 本机 MySQL `3306`、Redis `6379` |
| [docker](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-website-modules/joeable-ecwms-website/src/main/resources/application-docker.yml) | 容器内 `8080`，Compose 映射到宿主机 `18081` | 通过容器服务名访问 MySQL 和 Redis |
| [prd](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-website-modules/joeable-ecwms-website/src/main/resources/application-prd.yml) | 模板监听 `127.0.0.1:8080` | 按部署环境提供连接和凭据 |

## 配置项

| 配置 | 类型 | 用途 |
| --- | --- | --- |
| `server.address`、`server.port` | 字符串、整数 | 监听地址和端口 |
| `spring.datasource.url` | 字符串 | MySQL JDBC 连接地址及数据库 |
| `spring.datasource.druid.max-active` | 整数 | 模板设置连接池最大活动连接数为 20 |
| `spring.data.redis.host`、`spring.data.redis.port` | 字符串、整数 | 会话和缓存使用的 Redis |
| `spring.data.redis.connect-timeout`、`spring.data.redis.timeout` | 时长 | 模板分别设为 `3s` |
| `spring.cache.redis.time-to-live` | 时长 | 缓存的默认有效期 `10m` |

登录票据和会话的有效期独立配置，见[登录配置](../../admin/system/sys-login.md#登录配置)。

## 上传容量

公共 `application.yml` 为所有运行环境设置以下上限。

```yaml
spring:
  servlet:
    multipart:
      max-file-size: 100MB
      max-request-size: 101MB
```

文件上限为 100 MiB（104857600 字节），额外 1 MiB 供表单边界和请求字段使用。经过反向代理时同时核对请求体上限和超时时间。上传失败时区分代理直接返回的 HTTP 错误与应用返回的 `4013`。业务限制见[文件管理](../../admin/basedata/sys-file.md#服务端接入)。

## 正式环境运行

1. 将打包生成的 `joeable-website-modules/joeable-ecwms-website/target/joeable-ecwms-website-1.0.0.jar` 放入发布目录。
2. 参照 [prd 配置模板](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-website-modules/joeable-ecwms-website/src/main/resources/application-prd.yml) 在发布目录创建 `config/application-prd.yml`。填写服务监听地址和端口、MySQL 连接及 Redis 连接信息。实际凭证由部署方管理。
3. 在发布目录执行以下命令，显式启用 `prd` 并加载外部配置。

```powershell
java -jar './joeable-ecwms-website-1.0.0.jar' --spring.profiles.active=prd --spring.config.additional-location=file:./config/application-prd.yml
```

## 页面和接口

应用部署在站点根路径。浏览器访问 `/` 后通过 Hash 路由进入登录页，生产页面直接请求同源的 `/system`、`/rights`、`/basedata` 等接口。若接入反向代理，保留请求路径和 `Authorization` 头。

Website 仅对 `/`、`/index.html`、`/favicon.ico`、`/_app-config-*.js`、`/assets/**` 的 GET、HEAD 请求开放静态访问。`/assets/` 专用于带哈希的构建资源，可长期缓存。首页和运行配置禁止缓存。业务接口沿用 Admin 认证。

## 仓储作业环境

先按[本地部署](../deployment/docker.md)核对 24 张基础资料与规则表、13 张入库与库存表、6 张库内作业表和 10 张出库表。分别导入[网页和手持端资源](../development/resources.md)。业务日期依赖仓库时区，使用前检查仓库服务关系、有效货主、商品主单位、包装层级、条码和收货库位。出库另核对复核区库位、启用车辆和[出库权限](../development/resources.md)。

[手持端](../mobile/index.md)在设备本地设置 Website 地址。后端复用现有 Admin 的身份认证和组织权限，单独授权手持端页面及操作。测试与正式服务应使用各自的账号及地址。

## 查询数据范围

ECWMS 的 [DataScopeProvider](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-website-modules/joeable-ecwms-website/src/main/java/com/joeableframework/website/ecwms/config/EcwmsDataScopeConfiguration.java) 按当前请求的 `dataScopeCode` 解析四种范围，缺失或未知时返回 `null`，不为每条 SQL 查询身份。带组织归属的新业务查询应按需启用[数据范围过滤](../../framework/backend/data-scope/index.md)，写入由业务层检查目标归属。

## 用户展示缓存

[Website 配置](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-website-modules/joeable-ecwms-website/src/main/java/com/joeableframework/website/ecwms/config/SysUserDisplayCacheConfiguration.java) 为 `admin:sys-user:display` 绑定 `SysUserDisplay` 的 Jackson 序列化类型。缓存沿用应用的 Redis 有效期，默认为 10 分钟。其他接入应用启用该缓存时也需为此名称绑定相同类型。

- 单条 `getDisplayById` 使用 `@Cacheable`。键为统一小写的 UUID，值只包含用户 ID、账号、姓名，不缓存空结果。
- 管理端修改资料、个人中心修改资料和删除用户成功后，以数据库返回的用户 ID 发布 `SysUserDisplayChanged`。`@TransactionalEventListener` 在提交后通过 `@CacheEvict` 清理该用户的键。回滚不清理。密码、头像、启停和最近登录信息变更不影响该缓存。
- Website 只针对该缓存处理读写和失效异常。读取失败时查询数据库，写入或清理失败时记录告警。清理失败时，详情可能暂时显示旧名称，直至过期。Redis 认证凭证和其他缓存按各自的异常策略处理。
- [文件分页](../../admin/basedata/sys-file.md#文件接口)与[操作日志分页](../../admin/logging/sys-log.md#日志管理入口)使用 `listDisplayByIds`，查询本页不同用户的三个展示字段，在 `AdminNameContext` 内复用。列表不逐行调用缓存。权限、有效性及搜索条件始终由业务查询判断。
