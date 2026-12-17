# JoeableFramework 框架介绍

JoeableFramework 用 Spring Boot Starter 提供通用开发能力，用业务模块组织管理功能，再由 Website 组装可运行的应用。可以单独接入一个 Starter，也可以从 ECWMS 的完整管理后台开始。

## 从哪里开始

| 目标 | 第一步 | 完成标志 |
| --- | --- | --- |
| 在已有 Java 工程里使用框架 | [接入依赖](../getting-started/starter.md) | 能构建并使用所选 Starter |
| 在本机运行管理后台 | [快速开始](../getting-started/index.md) | 能用有效身份进入工作台 |
| 给后台增加功能 | [开发第一个管理功能](../getting-started/feature.md) | 页面能查询数据，按钮与接口权限一致 |
| 为应用选择扩展位置 | [整体架构与设计理念](../architecture/index.md) | 能区分框架扩展、业务规则与应用配置 |

## 源码交付范围

使用 Starter 时，从根 POM 构建所选模块及其上游依赖即可。运行完整后台时，需要同时取得 `joeable-logical-modules`、`joeable-website-modules`、`joeable-starter-modules` 和 `joeable-frontend-modules`。保留各目录的相对位置，Website 打包和数据库初始化都会跨目录读取文件。

ECWMS Website 直接装配 Logical Admin。`joeable-logical-ecwms` 是独立的 Maven 模块，未参与该应用的功能装配。技术文档和业务文档在 `joeable-document-modules` 下分别构建。

## 技术组成

后端以 JDK 21、Spring Boot 4.2.0 和 MyBatis-Plus 3.5.19 为基础。[依赖清单](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-starter-modules/joeable-dependencies/pom.xml) 管理 Java 依赖版本。前端采用 Vue 3、TypeScript、Vben Admin 和 Antdv Next，业务组件由 Joeable UI 提供。

ECWMS 使用 MySQL 保存管理数据，用 Redis 维护登录状态和缓存。构建时，前端静态资源随 Website 一起打包。只使用基础库时，无需启动这些服务。

## 模块与文档

按应用要解决的问题选择模块。表中列出直接接入各项能力的构件，组合使用时可先查看[依赖关系](../getting-started/starter.md#选择模块)。

| 功能 | Starter | 接入文档 |
| --- | --- | --- |
| Core 基础能力 | `joeable-starter-core` | [Core 基础能力](../backend/core/index.md) |
| Spring MVC 与 HTTP 异常响应 | `joeable-starter-web` | [Web 应用](../backend/web/index.md) |
| 文件存储与公开目录映射 | `joeable-starter-xfile` | [XFile 文件存储](../backend/xfile/index.md) |
| HTTP 客户端 | `joeable-starter-forest` | [Forest HTTP 客户端](../backend/forest/index.md) |
| 操作日志 | `joeable-starter-logging` | [操作日志](../backend/logging/index.md) |
| MyBatis-Plus | `joeable-starter-mybatis-plus` | [MyBatis-Plus](../backend/mybatis-plus/index.md) |
| 查询数据权限 | `joeable-starter-data-scope` | [查询数据权限](../backend/data-scope/index.md) |
| 登录与鉴权 | `joeable-starter-security` | [登录与鉴权](../backend/security/index.md) |
| Redis 缓存与 Lock4j 分布式锁 | `joeable-starter-cache` | [Redis 缓存与 Lock4j 分布式锁](../backend/cache/index.md) |

登录、用户、组织和角色等完整管理功能由 [Admin](../../admin/architecture/index.md) 提供。应用装配实例见 [ECWMS](../../ecwms/architecture/index.md)。
