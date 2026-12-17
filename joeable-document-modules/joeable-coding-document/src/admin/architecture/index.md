# Admin 模块架构

Admin 把账号、组织、角色、资源、字典、文件和日志封装在 `joeable-logical-admin` 中。应用组装层负责提供运行环境，同一套管理功能可由不同的 Servlet 应用加载。

## 接入应用

在 Website 中配置 MySQL 数据源和 Redis，按[建表脚本](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/_database/joeable-admin-schema.sql)准备数据表，完成[首个管理员初始化](../../ecwms/deployment/docker.md#首个管理员)。在应用模块中声明依赖。

```xml
<dependency>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-logical-admin</artifactId>
</dependency>
```

模块传递引入 Web Starter、Spring Boot Security 和 Bearer 认证依赖。登录和业务接口由 [Admin 默认过滤链](./access.md#默认过滤链)处理。

## Admin 组件注册

[AdminAutoConfiguration](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/common/config/AdminAutoConfiguration.java) 仅在 Servlet 应用中启用，扫描 `com.joeableframework.admin.modules` 及其子包。新增业务模块时按以下方式声明组件，Website 无需额外扫描或逐个导入。

- Controller 使用 `@RestController`，Facade、Service 使用 `@Service`，异常处理器使用 `@RestControllerAdvice`，其他 Spring 组件使用 `@Component`。
- MyBatis 接口使用 `org.apache.ibatis.annotations.Mapper`。只有标注该注解的接口才会被 Admin 的 `@MapperScan` 注册。
- Convert 接口使用 `org.mapstruct.Mapper`。[Admin 的编译配置](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/pom.xml) 为本模块设置了 Spring 组件模型，生成的实现类自带 `@Component`。按接口类型注入。

非 Servlet 应用不注册 Admin 业务组件、Mapper、登录配置属性和安全链。

## 开发入口

| 需求 | 从哪里开始 | 需要核对的边界 |
| --- | --- | --- |
| 接入登录页 | [系统登录](../system/sys-login.md) | 确认身份后再读取菜单和权限 |
| 增加管理功能 | [用户管理](../rights/sys-user.md) | Controller 校验请求，Facade 编排事务，Service 维护表级规则 |
| 设计授权 | [认证与权限体系](./access.md) | 分别确定能执行的操作、查询范围和可维护对象 |
| 展示业务值 | [数据字典](../basedata/sys-dict.md) | 统一枚举编码、选项和显示名称 |
| 保存附件 | [文件管理](../basedata/sys-file.md) | 分开处理物理内容和业务关联 |
| 接入审计 | [操作日志](../logging/sys-log.md)和[登录日志](../logging/sys-login-log.md) | 业务操作与认证事件分别采集并授权 |

要了解各功能如何共享账号、身份和资源，先阅读[数据模型](./data-model.md)。完整的开发顺序见[开发第一个管理功能](../../framework/getting-started/feature.md)。
