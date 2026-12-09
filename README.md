# JoeableFramework

JoeableFramework 将通用后台能力封装为可复用的 Spring Boot Starter，供 Java 业务系统按需引入。

## Maven 接入

业务应用可继承 `joeable-starter-parent`，或导入 `joeable-dependencies` BOM，再按需引入 Starter。模块清单见 [根 POM](pom.xml)。

## 模块与文档

| 功能 | Starter | 接入文档 |
| --- | --- | --- |
| Core 基础能力 | `joeable-starter-core` | [Core 基础能力](joeable-starter-modules/_document/core.md) |
| 操作日志 | `joeable-starter-core` | [操作日志](joeable-starter-modules/_document/logging.md) |
| MyBatis-Plus | `joeable-starter-mybatis-plus` | [MyBatis-Plus](joeable-starter-modules/_document/mybatisplus.md) |
| 查询数据权限 | `joeable-starter-data-scope` | [查询数据权限](joeable-starter-modules/_document/datascope.md) |
| 登录与鉴权 | `joeable-starter-security` | [登录与鉴权](joeable-starter-modules/_document/security.md) |
| Redis 缓存与 Lock4j 分布式锁 | `joeable-starter-cache` | [Redis 缓存与 Lock4j 分布式锁](joeable-starter-modules/_document/cache.md) |

## 验证

在仓库根目录执行 `mvn -pl :joeable-starter-core -am verify`，验证 Core Starter。
