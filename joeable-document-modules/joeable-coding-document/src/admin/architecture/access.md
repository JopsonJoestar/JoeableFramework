# 认证与权限体系

一次请求先确定登录身份，再检查操作权限。查询和写入各自有独立的范围限制。以部门管理员为例，能在用户列表查到其他部门的员工，仍可能无法修改该员工的资料或授予身份。

## 三种权限

```text
已认证的身份
  ├─ 角色 → 角色授权 → 有效资源 → 菜单和操作
  ├─ 所属组织 ＋ 基础数据范围 ＋ 额外组织 → 查询条件
  └─ 组织层级 ＋ 角色层级 ＋ 管理资格 → 允许维护的对象
```

| 判断 | 作用位置 | 接入方式 |
| --- | --- | --- |
| 功能权限 | 菜单、按钮和服务端操作 | [资源管理](../rights/sys-res.md)登记权限码，[角色授权](../rights/sys-role-auth.md)分配资源，接口用[方法授权](../../framework/backend/security/index.md)检查 |
| 数据权限 | 应用声明了数据范围的查询 | [权限身份](../rights/sys-rights.md)提供范围，应用通过 [Data Scope](../../framework/backend/data-scope/index.md)将范围转换为查询条件 |
| 管理范围 | 维护组织、角色、用户和身份的事务 | Facade 校验操作者与目标对象的关系。例如维护跨组织账号要求[账号管理资格](../rights/sys-user.md#管理范围) |

权限以会话选中的一个身份为准。切换身份需要重新确定组织、角色和授权。按钮是否显示只影响页面交互，服务端独立校验每次操作。

## 默认过滤链

[AdminSecurityAutoConfiguration](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/common/config/AdminSecurityAutoConfiguration.java) 在 Spring Boot 默认 Servlet 安全链之前注册两条无状态链。请求只经过首条匹配的链。

登录 Facade 和 Bearer 过滤器通过 `@Qualifier("loginAuthenticationManager")` 共用一个 `ProviderManager`。它按凭证类型选择对应的 `AuthenticationProvider`，Website 可以另外声明自己的认证管理器。

| 顺序 | 过滤链 | 认证方式 |
| --- | --- | --- |
| `1` | `loginFilterChain` | 仅放行登录、登出的 POST 请求。密码登录由 `DaoAuthenticationProvider` 验密，已有令牌不会阻止重新登录或登出 |
| 最低优先级 | `bearerTokenFilterChain` | `BearerTokenAuthenticationFilter` 提取令牌，由 `BearerTokenAuthenticationProvider` 校验会话。新增业务路径自动受保护，按操作声明方法权限 |

两条链均不使用浏览器自动附带的凭证，关闭 CSRF 校验。业务链仅接受 `Authorization: Bearer` 请求头。未认证时不发送 `WWW-Authenticate` 挑战头。Redis 会话故障返回业务码 `5003`，客户端保留当前令牌。详见 [系统登录](../system/sys-login.md#bearer-请求与实时授权)。

## Website 自定义策略

- 特定接口可声明 `@Order(2)` 的 `SecurityFilterChain`，通过 `securityMatcher(...)` 精确限定范围，并配置自身认证策略。使用 Cookie、HTTP Session 或表单认证的接口须在专用链中保留 CSRF 保护。其他请求仍由 Admin 处理。
- 完全接管时，在 `@SpringBootApplication(exclude = AdminSecurityAutoConfiguration.class)` 中排除默认安全装配。Website 负责覆盖全部业务请求，并提供登录 Facade 依赖的名为 `loginAuthenticationManager` 的 `AuthenticationManager`。

[ECWMS 的静态资源配置](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-website-modules/joeable-ecwms-website/src/main/java/com/joeableframework/website/ecwms/config/StaticResourceSecurityConfiguration.java)展示了如何限定内嵌前端的访问范围。业务接口继续由 Admin 验证会话。
