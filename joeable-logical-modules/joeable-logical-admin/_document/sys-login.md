# 系统登录与登出

登录入口位于 `modules.system`。ECWMS Website 用两条无状态的安全过滤链分别处理登录入口和业务请求。首次接入须由部署方预置管理员。 [安全过滤链](../../../joeable-website-modules/joeable-ecwms-website/src/main/java/com/joeableframework/website/ecwms/config/SecurityConfiguration.java) · [首个管理员](../../../joeable-website-modules/joeable-ecwms-website/_docker/README.md#首个管理员)

## HTTP 接口

| 请求 | 成功返回 |
| --- | --- |
| `POST /system/login/sign-in`，JSON 提交 `sysUserCode` 和 `sysUserPwd` | 一个可用身份时，`data.status` 为 `AUTHENTICATED`，返回 `accessToken` 和有效秒数 `expiresIn` |
| 同一账号有多个可用身份 | `data.status` 为 `SELECT_RIGHTS`，返回一次性 `loginTicket` 及 `rightsOptions`。每项为 `SysRightsDetail`，含 `sysRightsId` 和用户、角色、组织各自的 ID、编码与名称 |
| `POST /system/login/sign-in`，JSON 提交 `loginTicket` 和 `sysRightsId` | 核对票据、账号与当前有效身份后返回 `AUTHENTICATED` |
| `POST /system/login/sign-out`，通过 `Authorization: Bearer <accessToken>` 提交令牌 | 删除当前会话并返回 `R<Void>`。格式有效的令牌已到期或已删除时，重复调用返回成功 |

登录和登出由独立的过滤链放行这两个 POST 接口。登录时忽略旧的 Authorization 头。登出由 `DefaultBearerTokenResolver` 解析请求头，撤销成功后由 `SecurityContextLogoutHandler` 清理上下文。两者的响应均禁止缓存。

| 情形 | HTTP | 业务码 |
| --- | --- | --- |
| 登录参数校验失败、混用两组凭证 | 400 | 1000 |
| 账号或密码无效、停用、锁定、同名记录不唯一、票据失效、业务请求缺少有效会话 | 401 | 2000 |
| 无可选身份、确认时身份不可用、缺少操作权限 | 403 | 2001 |
| 密码登录写入版本冲突，重试耗尽 | 409 | 3002 |
| Redis 读取、签发或撤销失败 | 503 | 5001 |

## 密码认证与身份确认

`LoginController` 调用 `LoginFacade`，在 `READ_COMMITTED` 事务中按账号原值读取状态和版本。登录保留账号的空白和大小写，匹配规则由数据库列的排序规则决定。查到多条未删除记录时拒绝登录。密码最多 72 个 UTF-8 字节。

`loginAuthenticationManager` 通过 `DaoAuthenticationProvider`、`LoginUserDetailsService` 和项目的 `PasswordEncoder` 验密。`ProviderManager` 在成功后清除密码散列。Facade 按验密前的版本更新失败计数，遇到冲突时重新读取并验密，最多尝试 5 次。两处账号读取在同一事务中可复用 MyBatis 一级缓存。验密主体与待确认票据均不能访问业务接口。

历史账号的 `version` 为 `NULL` 时，旧版本等值匹配更新零行。密码登录按版本冲突重试，耗尽后返回 `409 / 3002`。票据确认在消费后返回 `401 / 2000`。

## Bearer 请求与实时授权

客户端只通过 `Authorization: Bearer <accessToken>` 提交正式令牌。业务请求默认需要认证，受保护接口的 `401` 响应附带 `WWW-Authenticate: Bearer`。仅登录、登出和使用请求头凭证的账号 API 豁免 CSRF 校验。

1. `BearerTokenAuthenticationFilter` 将凭证交给 `loginSessionAuthenticationManager`。`LoginSessionAuthenticationProvider` 从 Redis 读取 `sysUserId` 和 `sysRightsId`，不续期。
2. `SysRightsService` 用这两个 ID 联合查询，用户、身份、角色和所属组织必须启用且未删除。任一失效时本次请求返回 `401 / 2000`。
3. `SysRightsExtraService` 读取当前身份的有效额外组织编码。`SysResService` 从当前角色获授的资源向上核对父链，仅加载可到达有效根标识的权限码。管理员沿用 [角色授权规则](sys-role-auth.md)。权限、组织和身份变更在下一次请求生效。
4. `LoginUserDetails.forSession(...)` 构造无密码、无原始令牌的主体。Spring Security 在本次请求内维护上下文，供 `@HasPermission`、审计和数据范围使用，请求结束时清理。授权信息不写入 Redis 或 HTTP Session。 [Spring Security 接入](../../../joeable-starter-modules/_document/security.md)

## 会话规则

- 每个会话独立过期。Redis 按账号保存令牌摘要及 `sysUserId`、`sysRightsId`，使用 Redis 7.4 的散列字段 TTL。账号停用、重置密码或逻辑删除成功后，在事务提交前撤销该账号的全部令牌和票据。Redis 操作失败会触发数据库回滚。登录事务未提交时尽力清理刚签发的凭证。
- 验密成功且失败计数清零成功后，才可发待确认票据。正式签发令牌前，在同一事务内按旧版本更新 UTC 最近登录时间和请求 IP。停用和签发通过账号行的条件写入确定先后顺序。
- 失败计数和最近登录信息通过 `updateFieldsById` 更新。Wrapper 显式写入各自的业务列，清零时窗口起点和锁定截止时间写入 `NULL`。写入成功后回写账号版本。
- 确认时先读取票据与账号版本，再用 Lua 原子消费票据，然后检查账号、锁定时间、候选身份及当前有效性。票据已消费但最近登录更新遇到版本冲突时，返回 `401 / 2000`，需要重新登录。 [账号锁定规则](sys-user.md#登录失败与锁定) · [权限身份规则](sys-rights.md#权限身份)
- 用应用 Profile 的 YAML 覆盖以下默认值。

```yaml
joeable:
  admin:
    login:
      failure-threshold: 5
      failure-window: 15m
      lock-duration: 30m
      ticket-ttl: 5m
      session-ttl: 8h
```
