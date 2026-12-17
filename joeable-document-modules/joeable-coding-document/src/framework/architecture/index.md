# 整体架构与设计理念

一次用户分页查询横跨页面、应用入口、业务模块和数据库。理解这些边界后，就能判断一个变更应该落在哪一层。

## 一次请求如何执行

![用户列表向 Website 发起请求，Admin 校验权限，MyBatis-Plus 查询 MySQL，结果通过 Web 返回给页面。](./request-layers.svg)

[Admin 用户管理](../../admin/rights/sys-user.md)允许跨组织查找人员，普通管理员只能看到基本资料。分页参数与返回结构由 [Core](../backend/core/index.md#分页查询) 定义，分页查询由 [MyBatis-Plus](../backend/mybatis-plus/query.md) 实现。

## 工程边界

| 工程 | 职责 | 开发入口 |
| --- | --- | --- |
| `joeable-starter-modules` | 依赖版本、自动装配与通用契约 | [Starter 清单](../introduction/index.md) |
| `joeable-logical-modules` | 按业务域组织接口、流程、持久化与业务表 | [Admin 模块设计](../../admin/architecture/index.md) |
| `joeable-website-modules` | 选择业务模块，提供运行配置并组装可执行应用 | [ECWMS 应用架构](../../ecwms/architecture/index.md) |
| `joeable-frontend-modules` | 后台应用、共享组件与工具 | [前端工程](../frontend/architecture/index.md) |
| `joeable-document-modules` | 独立维护技术与业务内容 | [文档站开发](../getting-started/documentation.md) |

[根 POM](https://github.com/JopsonJoestar/JoeableFramework/blob/main/pom.xml) 聚合 Java 模块。前端和文档分别使用自己的 pnpm 工作区。Website 在打包时调用前端构建，文档站独立发布。

## 如何选择扩展位置

| 变更 | 维护位置 | 原因 |
| --- | --- | --- |
| 为多个应用提供一种日志采集方式 | [Logging](../backend/logging/index.md) | 采集机制可跨应用使用 |
| 记录操作人并限制日志查看权限 | [Admin 操作日志](../../admin/logging/sys-log.md) | 依赖用户模型和角色授权 |
| 指定用户展示缓存的类型与异常处理 | [ECWMS 运行配置](../../ecwms/configuration/index.md) | 部署应用决定缓存策略 |
| 新增可复用的字典选择器 | [Joeable UI](../frontend/components/joeable.md) | 组件只消费约定的数据源 |

## 依赖方向

Website 选择业务模块，业务模块按需引入 Starter。通用模块通过接口接收应用提供的实现。例如日志模块定义记录服务，Admin 负责落库。新增功能前，先查看已有[自动装配条件](../getting-started/starter.md#自动装配如何生效)和扩展接口。
