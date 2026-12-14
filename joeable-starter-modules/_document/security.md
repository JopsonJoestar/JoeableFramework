# Spring Security 基础能力

继承 Starter Parent 或导入 Joeable BOM 的应用可引入以下依赖。

```xml
<dependency>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-starter-security</artifactId>
</dependency>
```

Starter 启用方法授权并提供默认的 `PasswordEncoder`。应用可声明同类型 Bean 接管密码编码。单独引入 Starter 不会注册 Joeable 的 `SecurityFilterChain`。使用 Admin 登录体系的 Website 可直接按 [Admin 默认认证](#admin-默认认证) 接入。

自建认证体系的 Servlet 应用可引入 `spring-boot-starter-security`，自行声明认证组件和过滤链，并按凭证传递方式配置请求匹配、会话管理和 CSRF 保护。

应用的认证实现验证身份后，可从服务端账户和授权数据构造登录主体，并将认证结果交给 Spring Security 保存到当前上下文。

```java
import com.joeableframework.security.principal.LoginUserDetails;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.util.Set;

// 在应用的 AuthenticationProvider 完成身份验证后返回认证结果。
var user = LoginUserDetails.forSession("1001", "alice", "Alice", "rights-1",
        "org-1", "001", "总部", Set.of("002"),
        "role-1", "OPERATOR", "操作员", Set.of("Admin:Rights:SysUser:Page"));
return UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities());
```

`getName()` 和 `getUsername()` 返回账号 `sysUserCode`，`sysUserName` 用于显示。`sysRightsId` 标识当前权限身份。当前组织由 `sysOrgId`、`sysOrgCode` 和 `sysOrgName` 表达，当前角色由 `sysRoleId`、`sysRoleCode` 和 `sysRoleName` 表达。主体根据角色编码生成角色权限，例如 `OPERATOR` 生成 `ROLE_OPERATOR`。权限码区分大小写，`ROLE_` 前缀留给角色。

`sysOrgCodes` 保存从服务端授权数据加载的额外组织编码，仅包含当前权限身份明确获授的额外组织。登录主体保存传入集合的不可变副本。未配置额外组织时使用空集合，轻量接入的三参数工厂方法默认提供空集合。

`LoginUserDetails.forPasswordAuthentication(...)` 用于构造 `UserDetailsService` 返回的验密对象。Spring Security 的 `ProviderManager` 在认证成功后清除该对象上的密码散列。身份确认后，应用用服务端授权数据经 `forSession(...)` 构造业务主体。`SecurityUtil.getLoginUser()` 和 `requireLoginUser()` 读取已认证的业务会话主体。

在经过 Spring 代理调用的 Bean 类或方法上使用 `com.joeableframework.security.annotation` 下的注解。

| 示例 | 要求 |
|---|---|
| `@HasPermission("Admin:Rights:SysUser:Page")` | 具备指定权限 |
| `@HasAnyPermission({"Admin:Rights:SysUser:Page", "Admin:Rights:SysUser:Create"})` | 具备任一权限 |
| `@HasRole("ADMINISTRATOR")` | 匹配指定角色 |
| `@HasAnyRole({"OPERATOR", "ADMINISTRATOR"})` | 匹配任一角色 |
| `@IsAuthenticated` | 当前主体为已认证的业务会话 `LoginUserDetails` |

同一注解类型优先取方法声明，不同类型的检查同时生效。已认证的 `ADMINISTRATOR` 可通过前两项的权限检查，角色检查按所声明的角色匹配。

自行声明过滤链时，可注入 `com.joeableframework.security.handler.SecurityErrorHandler` 处理认证和授权失败。需要认证挑战头的协议由应用的入口设置相应响应头。

```java
http.exceptionHandling(errors -> errors
        .authenticationEntryPoint(securityErrorHandler)
        .accessDeniedHandler(securityErrorHandler));
```

默认安全处理器按 [Core 标准响应](core.md#标准响应) 返回 HTTP `200` 和 `Cache-Control: no-store`。未认证使用业务码 `4001`，权限不足使用 `4003`。过滤链或方法鉴权拒绝请求后，不执行受保护的业务方法。

## Admin 默认认证

在配置好 Spring MVC、数据源和 Redis 的 Servlet Website 中引入下列依赖即可。Admin 已传递引入 Spring Boot Security 和 Bearer 认证依赖，Website 无需重复声明登录及业务认证配置。[ECWMS 的专用过滤链](../../joeable-website-modules/joeable-ecwms-website/src/main/java/com/joeableframework/website/ecwms/config/StaticResourceSecurityConfiguration.java) 仅开放内嵌前端的静态资源读取。

```xml
<dependency>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-logical-admin</artifactId>
</dependency>
```

### Admin 组件注册

[AdminAutoConfiguration](../../joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/common/config/AdminAutoConfiguration.java) 仅在 Servlet 应用中启用，扫描 `com.joeableframework.admin.modules` 及其子包。新增业务模块时按以下方式声明组件，Website 无需额外扫描或逐个导入。

- Controller 使用 `@RestController`，Facade、Service 使用 `@Service`，异常处理器使用 `@RestControllerAdvice`，其他 Spring 组件使用 `@Component`。
- MyBatis 接口使用 `org.apache.ibatis.annotations.Mapper`。只有标注该注解的接口才会被 Admin 的 `@MapperScan` 注册。
- Convert 接口使用 `org.mapstruct.Mapper`。[Admin 的编译配置](../../joeable-logical-modules/joeable-logical-admin/pom.xml) 为本模块设置了 Spring 组件模型，生成的实现类自带 `@Component`。按接口类型注入，原手工注册的 Bean 名称不再保留。

非 Servlet 应用不注册 Admin 业务组件、Mapper、登录配置属性和安全链。

### 默认过滤链

[AdminSecurityAutoConfiguration](../../joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/common/config/AdminSecurityAutoConfiguration.java) 在 Spring Boot 默认 Servlet 安全链之前注册两条无状态链。请求只经过首条匹配的链。

登录 Facade 和 Bearer 过滤器通过 `@Qualifier("loginAuthenticationManager")` 共用一个 `ProviderManager`。它按凭证类型选择对应的 `AuthenticationProvider`，Website 可以另外声明自己的认证管理器。

| 顺序 | 过滤链 | 认证方式 |
| --- | --- | --- |
| `1` | `loginFilterChain` | 仅放行登录、登出的 POST 请求。密码登录由 `DaoAuthenticationProvider` 验密，旧令牌不会阻止重新登录或登出 |
| 最低优先级 | `bearerTokenFilterChain` | `BearerTokenAuthenticationFilter` 提取令牌，由 `BearerTokenAuthenticationProvider` 校验会话。新增业务路径自动受保护，按操作声明方法权限 |

两条链均不使用浏览器自动附带的凭证，关闭 CSRF 校验。业务链仅接受 `Authorization: Bearer` 请求头。未认证时不发送 `WWW-Authenticate` 挑战头。Redis 会话故障返回业务码 `5003`，客户端保留当前令牌。详见 [系统登录](../../joeable-logical-modules/joeable-logical-admin/_document/sys-login.md#bearer-请求与实时授权)。

### Website 自定义策略

- 特定接口可声明 `@Order(2)` 的 `SecurityFilterChain`，通过 `securityMatcher(...)` 精确限定范围，并配置自身认证策略。使用 Cookie、HTTP Session 或表单认证的接口须在专用链中保留 CSRF 保护。其他请求仍由 Admin 处理。
- 完全接管时，在 `@SpringBootApplication(exclude = AdminSecurityAutoConfiguration.class)` 中排除默认安全装配。Website 负责覆盖全部业务请求，并提供登录 Facade 依赖的名为 `loginAuthenticationManager` 的 `AuthenticationManager`。

## 组合数据库、登录与数据权限

使用 Starter Parent 或导入 Joeable BOM 后，可以按下表在应用 POM 中添加依赖。

| 应用 | 直接引入 | 接入方式 |
|---|---|---|
| 轻量版 | `joeable-starter-security`、`joeable-starter-mybatis-plus` | 账号登录，用 `@IsAuthenticated` 保护业务方法，使用普通 Mapper 查询 |
| 完整版 | `joeable-starter-data-scope` | 登录、角色与权限检查，并通过 `DataScopeProvider` 限定查询主表范围。Data Scope 会传递引入 Security 和 MyBatis-Plus |

上表的两种组合均未引入 Admin，由业务装配凭证验证和 HTTP 过滤链。轻量版在验证凭证后用三参数 `forSession(...)` 建立登录主体。此时当前组织和角色字段为 `null`，额外组织编码集合和权限集合为空。

```java
var user = LoginUserDetails.forSession("1001", "alice", "Alice");
return UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities());
```

完整版使用 `forSession(...)` 填入当前权限身份、组织、额外组织编码和角色信息。在 Catalog 示例中，可给 Facade 方法同时声明 `@HasPermission("Example:Catalog:CatalogItem:Page")` 和 `@DataScope`，再用下方 Provider 授权。此例为持有目录读取权限的 `OPERATOR` 开放当前部门及下级的数据，并纳入登录主体明确获授的额外组织。 [Catalog 数据权限示例](datascope.md)

```java
import com.joeableframework.datascope.authorization.DataScopeEnum;
import com.joeableframework.datascope.authorization.DataScopeProvider;
import org.springframework.context.annotation.Bean;

@Bean
DataScopeProvider dataScopeProvider() {
    String catalogQuery = CatalogItemMapper.class.getName() + ".selectList";
    return (statementId, user) -> {
        if (catalogQuery.equals(statementId)
                && "OPERATOR".equals(user.getSysRoleCode())
                && user.getPermissions().contains("Example:Catalog:CatalogItem:Page")) {
            return DataScopeEnum.SUBTREE;
        }
        return null;
    };
}
```

`ADMINISTRATOR` 通过方法权限码检查。受保护查询的全量读取仍由应用的 Provider 显式授予 `DataScopeEnum.ALL`。
