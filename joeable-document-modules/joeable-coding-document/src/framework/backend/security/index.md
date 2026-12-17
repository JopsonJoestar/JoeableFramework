# 认证与方法授权

认证确定调用者是谁，方法授权检查调用者能否执行操作。查询能返回哪些记录由[数据权限](../data-scope/index.md)单独决定。已有账号体系的应用可以复用方法授权。需要完整登录与身份选择流程时，参阅 [Admin 认证与权限体系](../../../admin/architecture/access.md)。

## 引入依赖

继承 Starter Parent 或导入 Joeable BOM 的应用可引入以下依赖。

```xml
<dependency>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-starter-security</artifactId>
</dependency>
```

Starter 启用方法授权并提供默认的 `PasswordEncoder`。应用可声明同类型 Bean 接管密码编码。单独引入 Starter 不会注册 Joeable 的 `SecurityFilterChain`。使用 Admin 登录体系的 Website 可直接按 [Admin 默认认证](../../../admin/architecture/access.md#默认过滤链) 接入。

非 Web 应用只需上述依赖。方法授权、登录主体和密码编码均可独立运行。Security 默认不传递引入 `spring-security-web`、Servlet API 或 MVC。

## 构造登录主体

登录主体只携带业务执行所需的信息。凭证校验成功后，使用可信的账号、组织和授权信息构造会话主体。

```java
import com.joeableframework.security.principal.LoginUserDetails;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.util.Set;

// 在应用的 AuthenticationProvider 完成身份验证后返回认证结果。
var user = LoginUserDetails.forSession("1001", "alice", "Alice", "rights-1",
        "org-1", "001001", "仓储部", Set.of("001002"),
        "role-1", "001001", "操作员", Set.of("Admin:Rights:SysUser:Page"));
return UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities());
```

`getName()` 和 `getUsername()` 返回账号 `sysUserCode`，`sysUserName` 用于显示。`sysRightsId` 标识当前权限身份。当前组织由 `sysOrgId`、`sysOrgCode` 和 `sysOrgName` 表达，当前角色由 `sysRoleId`、`sysRoleCode` 和 `sysRoleName` 表达。主体根据角色编码生成角色权限，例如 `001001` 生成 `ROLE_001001`。权限码区分大小写，`ROLE_` 前缀留给角色。

`LoginUserDetails.forSession(...)` 支持在权限集合后传入可空的 `dataScopeCode`。由认证查询提供该值，省略时为 `null`。它不参与权限码判定或 JSON 输出，范围的解析由应用提供。

`sysOrgCodes` 保存从服务端授权数据加载的额外组织编码，仅包含当前权限身份明确获授的额外组织。登录主体保存传入集合的不可变副本。未配置额外组织时使用空集合，轻量接入的三参数工厂方法默认提供空集合。

`LoginUserDetails.forPasswordAuthentication(...)` 用于构造 `UserDetailsService` 返回的验密对象。Spring Security 的 `ProviderManager` 在认证成功后清除该对象上的密码散列。身份确认后，应用用服务端授权数据经 `forSession(...)` 构造业务主体。`SecurityUtil.getLoginUser()` 和 `requireLoginUser()` 读取已认证的业务会话主体。

## 声明方法权限

在经过 Spring 代理调用的 Bean 类或方法上使用 `com.joeableframework.security.annotation` 下的注解。

| 示例 | 要求 |
|---|---|
| `@HasPermission("Admin:Rights:SysUser:Page")` | 具备指定权限 |
| `@HasAnyPermission({"Admin:Rights:SysUser:Page", "Admin:Rights:SysUser:Create"})` | 具备任一权限 |
| `@HasRole("001")` | 匹配指定角色 |
| `@HasAnyRole({"001001", "001"})` | 匹配任一角色 |
| `@IsAuthenticated` | 当前主体为已认证的业务会话 `LoginUserDetails` |

同一注解类型优先取方法声明，不同类型的检查同时生效。已认证的 `001` 可通过前两项的权限检查，角色检查按所声明的角色匹配。

超级管理员角色精确匹配字符串 `001`，对应 `SecurityConstant.ADMINISTRATOR` 和角色权限 `ROLE_001`。`001001` 等下级编码属于普通角色。接入时保持角色数据、权限声明和初始化脚本的编码一致。Admin 使用[固定的角色层级编码](../../../admin/rights/sys-role.md)，独立应用可自定义普通角色编码。

## 接入 Servlet 应用

自建认证体系的 Servlet 应用引入 [Web Starter](../web/index.md) 和 `spring-boot-starter-security`。具备 Servlet 与 `spring-security-web` 时才会装配 `SecurityErrorHandler` 和 `SecurityExceptionHandler`。只有 Web 和 Joeable Security 时仍可使用方法授权，但缺少上述 HTTP 安全处理器。应用应自行声明认证组件和过滤链，并按凭证传递方式配置请求匹配、会话管理和 CSRF 保护。

自行声明过滤链时，可注入 `com.joeableframework.security.handler.SecurityErrorHandler` 处理认证和授权失败。需要认证挑战头的协议由应用的入口设置相应响应头。

```java
http.exceptionHandling(errors -> errors
        .authenticationEntryPoint(securityErrorHandler)
        .accessDeniedHandler(securityErrorHandler));
```

默认安全处理器按 [Core 标准响应](../core/index.md#标准响应) 返回 HTTP `200` 和 `Cache-Control: no-store`。未认证使用业务码 `4001`，权限不足使用 `4003`。过滤链或方法鉴权拒绝请求后，不执行受保护的业务方法。

已接入 Admin 时，可直接使用其[默认过滤链](../../../admin/architecture/access.md#默认过滤链)。仅需要方法授权的应用无需声明 HTTP 组件。

## 组合数据库、登录与数据权限

使用 Starter Parent 或导入 Joeable BOM 后，可以按下表在应用 POM 中添加依赖。

| 应用 | 直接引入 | 接入方式 |
|---|---|---|
| 方法授权组合 | `joeable-starter-security`、`joeable-starter-mybatis-plus` | 账号登录，用 `@IsAuthenticated` 保护业务方法，使用普通 Mapper 查询 |
| 数据范围组合 | `joeable-starter-data-scope` | 登录、角色与权限检查，并通过 `DataScopeProvider` 限定查询主表范围。Data Scope 会传递引入 Security 和 MyBatis-Plus |

上表的两种组合均未引入 Admin。提供 HTTP 接口时再引入 `joeable-starter-web` 和 `spring-boot-starter-security`，由业务装配凭证验证和 HTTP 过滤链。方法授权组合在验证凭证后用三参数 `forSession(...)` 建立登录主体。此时当前组织和角色字段为 `null`，额外组织编码集合和权限集合为空。

```java
var user = LoginUserDetails.forSession("1001", "alice", "Alice");
return UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities());
```

数据范围组合使用 `forSession(...)` 填入当前权限身份、组织、额外组织编码和角色信息。在 Catalog 示例中，可给 Facade 方法同时声明 `@HasPermission("Example:Catalog:CatalogItem:Page")` 和 `@DataScope`，再用下方 Provider 授权。此例为持有目录读取权限的 `OPERATOR` 开放当前部门及下级的数据，并纳入登录主体明确获授的额外组织。 [Catalog 数据权限示例](../data-scope/index.md)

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

`001` 通过方法权限码检查。受保护查询的全量读取仍由应用的 Provider 显式授予 `DataScopeEnum.ALL`。
