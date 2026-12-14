# 系统登录与登出

登录入口位于 `modules.system`。Servlet Website 引入 `joeable-logical-admin` 后，[AdminSecurityAutoConfiguration](../src/main/java/com/joeableframework/admin/common/config/AdminSecurityAutoConfiguration.java) 自动装配两条无状态过滤链。密码认证和 Bearer 会话认证共用 `loginAuthenticationManager`，由 `ProviderManager` 根据凭证类型分派。首次接入须由部署方预置管理员。 [首个管理员](../../../joeable-website-modules/joeable-ecwms-website/_docker/README.md#首个管理员)

Java 登录结果的 `status` 使用独立的 `LoginStatusEnum`。原来引用 `LoginResult.Status` 的 Java 调用方需切换类型并重新编译。登录状态不依赖字典查询。

## HTTP 接口

登录、身份确认、上下文和登出使用 [Core 标准响应](../../../joeable-starter-modules/_document/core.md#标准响应)，统一返回 HTTP `200` 并禁止缓存。仅 `code = 0` 时读取成功结果。

| 请求 | 成功返回 |
| --- | --- |
| `POST /system/login/sign-in`，JSON 提交 `sysUserCode` 和 `sysUserPwd` | 一个可用身份时，`data.status` 为 `AUTHENTICATED`，返回 `accessToken` 和有效秒数 `expiresIn` |
| 同一账号有多个可用身份 | `data.status` 为 `SELECT_RIGHTS`，返回一次性 `loginTicket` 及 `rightsOptions`。每项为 `SysRightsDetail`，含 `sysRightsId` 和用户、角色、组织各自的 ID、编码与名称 |
| `POST /system/login/sign-in`，JSON 提交 `loginTicket` 和 `sysRightsId` | 核对票据、账号与当前有效身份后返回 `AUTHENTICATED` |
| `GET /system/login/context`，携带 Bearer 令牌 | 返回当前权限身份、权限码和网页菜单，供客户端初始化及重新同步授权 |
| `POST /system/login/sign-out`，通过 `Authorization: Bearer <accessToken>` 提交令牌 | 删除当前会话并返回 `R<Void>`。格式有效的令牌已到期或已删除时，重复调用返回成功 |

`loginFilterChain` 优先匹配登录、登出地址，仅放行 POST。登录时忽略旧的 Authorization 头。登出由 `DefaultBearerTokenResolver` 解析请求头，撤销成功后由 `SecurityContextLogoutHandler` 清理上下文。两者的响应均禁止缓存。

| 失败情形 | 业务码 |
| --- | --- |
| 登录参数校验失败、混用两组凭证 | `4000` |
| 账号或密码无效、停用、锁定、票据失效、业务请求缺少有效会话 | `4001` |
| 无可选身份、确认时身份不可用、缺少操作权限 | `4003` |
| 密码登录版本冲突重试耗尽，或单身份更新最近登录信息时版本冲突 | `4103` |
| 数据库锁竞争 | `4109` |
| 验密前按账号查询到多条未删除记录 | `5199` |
| Redis 读取、签发或撤销失败 | `5003` |

登录请求须提供一组完整凭证。参数错误通过 [Core 参数校验](../../../joeable-starter-modules/_document/core.md#参数校验) 返回 `data.errors`，混用两组凭证时 `field` 为 `null`。错误响应不会回显密码或票据。参数校验失败不进入验密流程，不计入密码失败次数。

## 密码认证与身份确认

`LoginController` 调用 `LoginFacade`，在 `READ_COMMITTED` 事务中按账号原值读取状态和版本。登录账号非空白且最多 50 个字符，保留首尾空白和大小写，匹配规则由数据库列的排序规则决定。密码按原值验密，不能为纯空白，UTF-8 编码最多 72 字节。登录不检查新密码的最低长度，历史短密码仍可使用。新密码要求见[账号写入规则](sys-user.md#写入规则)。

`SysUserService.getBySysUserCode` 使用 `getOneOpt` 查询。未找到账号时按凭证无效处理。验密前匹配多条未删除记录时，`getOneOpt` 抛出 `TooManyResultsException`，由 `GlobalExceptionHandler` 记录异常并返回通用错误。此时不更新失败计数，不签发令牌或登录票据。

`LoginFacade` 向 `loginAuthenticationManager` 提交 `UsernamePasswordAuthenticationToken`。`DaoAuthenticationProvider` 通过 `LoginUserDetailsService` 加载账号并使用项目的 `PasswordEncoder` 验密。`ProviderManager` 在成功后清除密码散列。Facade 按验密前的版本更新失败计数，遇到冲突时重新读取并验密，最多尝试 5 次。两处账号读取在同一事务中可复用 MyBatis 一级缓存。验密主体与待确认票据均不能访问业务接口。

历史账号的 `version` 为 `NULL` 时，旧版本等值匹配更新零行。密码登录按版本冲突重试，耗尽后返回 `4103`。票据确认在消费后返回 `4001`。

## Bearer 请求与实时授权

`bearerTokenFilterChain` 覆盖其余业务路径，新增接口默认要求认证。客户端只通过 `Authorization: Bearer <accessToken>` 提交正式令牌。缺少有效凭证时返回 `4001`，不附加 `WWW-Authenticate`。Redis 故障在过滤链和 MVC 中均返回 `5003`。

默认业务链不接受 Cookie、HTTP Session 或 HTTP Basic 认证，关闭 CSRF 校验，无需维护业务路径清单。使用浏览器自动附带凭证的接口必须配置独立过滤链并保留 CSRF 保护。详见 [Website 自定义策略](../../../joeable-starter-modules/_document/security.md#website-自定义策略)。

1. `BearerTokenAuthenticationFilter` 向 `loginAuthenticationManager` 提交 `BearerTokenAuthenticationToken`。`BearerTokenAuthenticationProvider` 从 Redis 读取 `sysUserId` 和 `sysRightsId`，不续期。
2. `SysRightsService` 用这两个 ID 联合查询，用户、身份、角色和所属组织必须启用且未删除。任一失效时本次请求返回 `4001`。
3. `SysRightsExtraService` 读取当前身份的有效额外组织编码。`SysResService` 从当前角色获授的资源向上核对父链，仅加载可到达有效根标识的权限码。管理员沿用 [角色授权规则](sys-role-auth.md)。权限、组织和身份变更在下一次请求生效。
4. `LoginUserDetails.forSession(...)` 构造无密码、无原始令牌的主体。Spring Security 在本次请求内维护上下文，供 `@HasPermission`、审计和数据范围使用，请求结束时清理。授权信息不写入 Redis 或 HTTP Session。 [Spring Security 接入](../../../joeable-starter-modules/_document/security.md)

## 登录上下文

`GET /system/login/context` 只接受已认证的会话，无需用户管理权限。服务端从当前登录主体取得身份和权限码，再按当前角色查询网页菜单。客户端不提交用户、组织或角色 ID。响应禁止缓存。

| `data` 属性 | 内容 |
| --- | --- |
| `currentRights` | 与候选项同结构的 `SysRightsDetail`，包含当前用户、权限身份、组织和角色 |
| `permissions` | 权限码字符串数组，按现有角色授权范围加载。客户端不得从菜单反推按钮权限 |
| `menus` | [网页菜单树](sys-res.md#网页导航)，没有授权菜单时返回空数组 |

ECWMS 在登录、刷新和重新打开页面时加载上下文。多身份选择期间，票据仅保存在当前页面内存中。身份确认结果无法确定时须重新登录。正式令牌沿用 Vben 的持久化机制，页面脚本可读取，客户端不保存密码或票据。

携带当前令牌的业务请求收到 `4001` 后清除本地状态并重新登录。登录和身份确认失败由登录页提示。收到 `4003` 后同步一次授权，失去访问权限时返回工作台，原业务请求不重放。收到 `5003` 时保留会话，可重新加载上下文。主动登出时清理浏览器状态，若服务端撤销失败则提示用户。

## 会话规则

登录会话和身份确认票据是 `modules.system.domain.session` 下的独立不可变模型。

| 模型 | Redis JSON 字段 | 用途 |
| --- | --- | --- |
| [LoginSession](../src/main/java/com/joeableframework/admin/modules/system/domain/session/LoginSession.java) | `sysUserId`、`sysRightsId` | Bearer 认证时按已确认的身份加载当前授权 |
| [LoginTicket](../src/main/java/com/joeableframework/admin/modules/system/domain/session/LoginTicket.java) | `sysUserId`、`sysRightsIds` | 确认身份时核对验密后提供的候选身份集合 |

[LoginCredentialStore](../src/main/java/com/joeableframework/admin/modules/system/session/LoginCredentialStore.java) 负责凭证签发、读取和撤销。同一账号的凭证共用一个 Redis Hash，键包含账号摘要。每份凭证使用独立的随机串，字段名由 `session:` 或 `ticket:` 加随机串摘要组成。

- [签发脚本](../src/main/resources/lua/admin/issue-login-credential.lua) 仅写入新字段，用 Redis 7.4 的 `HEXPIRE` 设置独立有效期，设置失败时删除刚写入的字段。正式会话默认 8 小时，票据默认 5 分钟。
- Redis 读写故障由存储层转换为 [ServiceUnavailableException](../../../joeable-starter-modules/_document/core.md#服务暂不可用)。Bearer 过滤链通过 `HandlerExceptionResolver` 复用 Core 的异常响应，返回 `5003`，不附加认证挑战头。凭证失效仍按 `4001` 处理。
- 账号停用、重置密码或逻辑删除成功后，在事务提交前撤销该账号的全部令牌和票据。Redis 操作失败会触发数据库回滚。登录事务未提交时尽力清理刚签发的凭证。
- 验密成功且失败计数清零成功后，才可发待确认票据。正式签发令牌前，在同一事务内按旧版本更新 UTC 最近登录时间和请求 IP。停用和签发通过账号行的条件写入确定先后顺序。
- 失败计数和最近登录信息通过 `updateFieldsById` 更新。Wrapper 显式写入各自的业务列，清零时窗口起点和锁定截止时间写入 `NULL`。写入成功后回写账号版本。
- 确认时先读取票据与账号版本，再由[票据消费脚本](../src/main/resources/lua/admin/consume-login-ticket.lua)原子检查并删除有效票据，然后检查账号、锁定时间、候选身份及当前有效性。票据已消费但最近登录更新遇到版本冲突时，返回 `4001`，需要重新登录。 [账号锁定规则](sys-user.md#登录失败与锁定) · [权限身份规则](sys-rights.md#权限身份)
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
