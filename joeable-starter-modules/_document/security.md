# Spring Security 基础能力

继承 Starter Parent 或导入 Joeable BOM 的应用可引入以下依赖。

```xml
<dependency>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-starter-security</artifactId>
</dependency>
```

Starter 启用方法授权并提供默认的 `PasswordEncoder`。应用可声明同类型 Bean 接管密码编码。账号查询、身份验证、HTTP 路径授权及过滤链由业务应用装配。需要 Spring Boot 管理 Servlet 安全过滤器注册的应用可同时加入官方 `spring-boot-starter-security`，并声明自己的认证组件和 `SecurityFilterChain`。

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

在 Servlet 应用的过滤链中注入 `com.joeableframework.security.handler.SecurityErrorHandler` 并配置错误处理。需要认证挑战头的协议由应用的入口设置相应响应头。

```java
http.exceptionHandling(errors -> errors
        .authenticationEntryPoint(securityErrorHandler)
        .accessDeniedHandler(securityErrorHandler));
```

未认证时返回 HTTP `401`、业务码 `2000`，权限不足返回 HTTP `403`、业务码 `2001`。MVC 调用受保护的方法时也会按同一规则返回 `R`。

## ECWMS Website 的接入方式

- [Admin 自动装配](../../joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/common/config/AdminAutoConfiguration.java) 注册两套 `AuthenticationManager`。密码登录显式注入 `loginAuthenticationManager`。正式请求使用 `loginSessionAuthenticationManager`，仅接受 Bearer 认证，Redis 中的会话指向已确认的权限身份。
- [Website 安全配置](../../joeable-website-modules/joeable-ecwms-website/src/main/java/com/joeableframework/website/ecwms/config/SecurityConfiguration.java) 使用 `spring-boot-starter-security` 和 Admin 引入的 `spring-security-oauth2-resource-server`。登录、登出使用单独的过滤链。其余请求由 `BearerTokenAuthenticationFilter` 认证并维护请求上下文，未认证时附带 Bearer 挑战头。两条链均使用 `STATELESS`，禁用表单登录、HTTP Basic 和默认登出入口。
- Redis 故障在 MVC 和认证过滤器中均映射为 `503 / 5001`。当前应用每次请求按已确认身份查询角色、额外组织和权限码。授权及会话策略见 [系统登录](../../joeable-logical-modules/joeable-logical-admin/_document/sys-login.md#bearer-请求与实时授权)。其他接入应用按自身凭证和存储约定装配。

## 组合数据库、登录与数据权限

使用 Starter Parent 或导入 Joeable BOM 后，可以按下表在应用 POM 中添加依赖。

| 应用 | 直接引入 | 接入方式 |
|---|---|---|
| 轻量版 | `joeable-starter-security`、`joeable-starter-mybatis-plus` | 账号登录，用 `@IsAuthenticated` 保护业务方法，使用普通 Mapper 查询 |
| 完整版 | `joeable-starter-data-scope` | 登录、角色与权限检查，并通过 `DataScopeProvider` 限定查询主表范围。Data Scope 会传递引入 Security 和 MyBatis-Plus |

两种应用都由业务装配凭证验证和 HTTP 过滤链。轻量版在验证凭证后用三参数 `forSession(...)` 建立登录主体。此时当前组织和角色字段为 `null`，额外组织编码集合和权限集合为空。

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
