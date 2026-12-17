# 系统登录与会话管理

登录分为验证账号和确认工作身份两步。一个账号只有一个可用身份时，服务端直接签发会话。多个身份时，客户端先完成选择。

![验密后无可用身份时拒绝登录，一个身份时直接签发会话，多个身份时先选择并提交票据，成功后读取登录上下文。](./login-flow.svg)

应用接入见 [Admin 默认过滤链](../architecture/access.md#默认过滤链)。准备本地环境时按[快速开始](../../framework/getting-started/index.md)初始化数据。

## HTTP 接口

登录、身份确认、上下文和登出使用 [Core 标准响应](../../framework/backend/core/index.md#标准响应)，统一返回 HTTP `200` 并禁止缓存。仅 `code = 0` 时读取成功结果。

| 请求 | 成功返回 |
| --- | --- |
| `POST /system/login/sign-in`，JSON 提交 `sysUserCode` 和 `sysUserPwd` | 一个可用身份时，`data.status` 为 `AUTHENTICATED`，返回 `accessToken` 和有效秒数 `expiresIn` |
| 同一账号有多个可用身份 | `data.status` 为 `SELECT_RIGHTS`，返回一次性 `loginTicket` 及 `rightsOptions`。每项为 `SysRightsDetail`，含 `sysRightsId` 和用户、角色、组织各自的 ID、编码与名称 |
| `POST /system/login/sign-in`，JSON 提交 `loginTicket` 和 `sysRightsId` | 核对票据、账号与当前有效身份后返回 `AUTHENTICATED` |
| `GET /system/login/context`，携带 Bearer 令牌 | 返回当前权限身份、头像文件 ID、权限码和网页菜单，供客户端初始化及重新同步授权 |
| `POST /system/login/sign-out`，通过 `Authorization: Bearer <accessToken>` 提交令牌 | 删除当前会话并返回 `R<Void>`。格式有效的令牌已到期或已删除时，重复调用返回成功 |

`loginFilterChain` 优先匹配登录、登出地址，仅放行 POST。登录时忽略已有的 Authorization 头。登出由 `DefaultBearerTokenResolver` 解析请求头，撤销成功后由 `SecurityContextLogoutHandler` 清理上下文。两者的响应均禁止缓存。

`status` 由 `LoginStatusEnum` 定义，不依赖字典查询。`SELECT_RIGHTS` 阶段只能提交候选身份，不能携带票据访问业务接口。

### 登录失败的处理

| 失败情形 | 业务码 |
| --- | --- |
| 登录参数校验失败、混用两组凭证 | `4000` |
| 用户代码或密码无效、账号停用、锁定、票据失效、业务请求缺少有效会话 | `4001` |
| 无可选身份、确认时身份不可用、缺少操作权限 | `4003` |
| 密码登录版本冲突重试耗尽，或单身份更新最近登录信息时版本冲突 | `4103` |
| 数据库锁竞争 | `4109` |
| 验密前按用户代码查询到多条未删除记录 | `5199` |
| Redis 读取、签发或撤销失败 | `5003` |

登录请求须提供一组完整凭证。参数错误通过 [Web 参数校验](../../framework/backend/web/index.md#参数校验) 返回 `data.errors`，混用两组凭证时 `field` 为 `null`。错误响应不会回显密码或票据。参数校验失败不进入验密流程，不计入密码失败次数。

## 密码认证与身份确认

`LoginController` 调用 `LoginFacade`，在 `READ_COMMITTED` 事务中按用户代码原值读取状态和版本。用户代码非空白且最多 50 个字符，保留首尾空白和大小写，匹配规则由数据库列的排序规则决定。密码按原值验密，不能为纯空白，UTF-8 编码最多 72 字节。登录不检查新密码的最低长度。新密码要求见[账号写入规则](../rights/sys-user.md#写入规则)。

`SysUserService.getBySysUserCode` 使用 `getOneOpt` 查询。未找到账号时按凭证无效处理。验密前匹配多条未删除记录时，`getOneOpt` 抛出 `TooManyResultsException`，由 `GlobalExceptionHandler` 记录异常并返回通用错误。此时不更新失败计数，不签发令牌或登录票据。

`LoginFacade` 向 `loginAuthenticationManager` 提交 `UsernamePasswordAuthenticationToken`。`DaoAuthenticationProvider` 通过 `LoginUserDetailsService` 加载账号并使用项目的 `PasswordEncoder` 验密。`ProviderManager` 在成功后清除密码散列。

验密失败时记录失败计数，验密成功时清零。两种写入都按验密前的版本匹配。冲突时重新读取账号并验密，最多尝试 5 次。同一事务中的账号读取可复用 MyBatis 一级缓存。`version` 为空时条件更新无法命中，密码登录耗尽重试返回 `4103`，票据确认在消费后返回 `4001`。

## 登录失败与锁定

- 登录密码输错和[本人改密](./sys-profile.md)时原密码输错共用同一用户 ID 的失败计数。默认从首次输错起 15 分钟内连续失败 5 次时，第 5 次立即触发 30 分钟锁定。阈值、计数窗口和锁定时长由应用配置。
- `login_fail_start` 记录当前计数窗口的起点，`login_fail_count` 为空时按 0 处理。`login_locked_until` 为空表示未锁定。锁定期间拒绝登录，重复尝试不延长锁定时间。
- 锁定到期后，下次尝试重新计数。未锁定的计数窗口到期时，也从下一次尝试重新计数。密码通过时清零失败次数，清空窗口起点和锁定时间。正式签发会话时更新 `last_login_time` 和 `last_login_ip`。
- [LoginFacade](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/system/facade/impl/LoginFacade.java) 的 `recordPasswordFailure` 统一判断是否计数，计算失败次数、窗口起点及锁定截止时间。账号不存在、停用、密码散列为空或仍在锁定期时跳过计数。
- [SysUserService](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/service/impl/SysUserService.java) 通过 `updateLoginFailuresById` 写入这三个字段。`clearPasswordFailures` 将次数置为 0，窗口起点和锁定截止时间置为 `NULL`。
- 失败状态和最近登录信息通过 `updateFieldsById` 匹配读取时的版本号，成功后递增版本并填充更新审计。计数写入冲突时由调用方处理。密码登录会重新读取并验密，本人改密返回版本冲突。

## Bearer 请求与实时授权

`bearerTokenFilterChain` 覆盖其余业务路径，新增接口默认要求认证。客户端只通过 `Authorization: Bearer <accessToken>` 提交正式令牌。缺少有效凭证时返回 `4001`，不附加 `WWW-Authenticate`。Redis 故障在过滤链和 MVC 中均返回 `5003`。

1. `BearerTokenAuthenticationFilter` 向 `loginAuthenticationManager` 提交 `BearerTokenAuthenticationToken`。`BearerTokenAuthenticationProvider` 从 Redis 读取 `sysUserId` 和 `sysRightsId`，不续期。
2. `SysRightsService` 用这两个 ID 联合查询，用户、身份、角色和所属组织必须启用且未删除。任一失效时本次请求返回 `4001`。
3. `SysRightsExtraService` 直接从 `sys_rights_extra` 读取当前身份未删除的组织编码，按组织路径规则过滤并去重，无需再关联组织表。[停用组织](../rights/sys-org.md#管理页面)与撤销指向它的额外授权同时提交，已有会话从下一次请求起失去该项额外范围。重新启用后需重新授权。
4. `SysResService` 从当前角色获授的资源向上核对父链，只加载父链各级均已启用、未删除、所属应用一致且最终到达该应用根标识的权限码。管理员沿用 [角色授权规则](../rights/sys-role-auth.md)。权限、组织和身份变更在下一次请求生效。
5. `LoginUserDetails.forSession(...)` 构造无密码、无原始令牌的主体。当前身份的 `r.data_scope` 随有效身份查询传入 `dataScopeCode`。基础范围和额外组织只取当前身份，切换身份时重新加载，不合并其他部门权限，也不将范围编码加入对外响应或 Redis。Spring Security 在本次请求内维护上下文，供 `@HasPermission`、审计和数据范围使用，请求结束时清理。授权信息不写入 Redis 或 HTTP Session。 [Spring Security 接入](../../framework/backend/security/index.md)

## 登录上下文

`GET /system/login/context` 只接受已认证的会话，无需用户管理权限。服务端从当前登录主体取得身份和权限码，再按当前角色查询网页菜单。客户端不提交用户、组织或角色 ID。响应禁止缓存。

`LoginFacade` 指定网页资源树根节点。角色编码精确等于 `001` 时直接加载全部有效菜单。其他角色先读取已授权的资源 ID，集合为空时直接返回空菜单。资源服务通过 `listEnabledMenusByRootId` 按 `SYS_RES_WEB_TREE` 的应用 ID 读取已启用且未删除的目录和菜单。按授权 ID 筛选菜单后，从网页根节点按父子关系组树，隐藏停用目录下的菜单、不可达节点和空目录。按钮和手持终端资源不生成网页导航。此过程只在加载上下文时执行，每次请求认证仍用一条权限码查询检查资源及其祖先。

| `data` 属性 | 内容 |
| --- | --- |
| `currentRights` | 与候选项同结构的 `SysRightsDetail`，包含当前用户、权限身份、组织和角色 |
| `avatarFileId` | 本人头像文件 ID，可为空。用作客户端刷新标识，带当前令牌调用[个人中心](./sys-profile.md#头像与文件)的 `GET /system/profile/avatar` 读取图片 |
| `permissions` | 权限码字符串数组，按现有角色授权范围加载。客户端不得从菜单反推按钮权限 |
| `menus` | [网页菜单树](../rights/sys-res.md#网页导航)，没有授权菜单时返回空数组 |

在浏览器中，候选票据仅保存在选择页面的内存里。确认结果不明时重新登录。正式令牌由客户端持久化，密码和票据不落盘。会话失效、授权变化和服务不可用的处理见 [ECWMS 请求策略](../../ecwms/development/requests.md)。

## 会话规则

登录会话和身份确认票据是 `modules.system.domain.session` 下的独立不可变模型。

| 模型 | Redis JSON 字段 | 用途 |
| --- | --- | --- |
| [LoginSession](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/system/domain/session/LoginSession.java) | `sysUserId`、`sysRightsId` | Bearer 认证时按已确认的身份加载当前授权 |
| [LoginTicket](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/system/domain/session/LoginTicket.java) | `sysUserId`、`sysRightsIds` | 确认身份时核对验密后提供的候选身份集合 |

[LoginCredentialStore](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/system/session/LoginCredentialStore.java) 负责凭证签发、读取和撤销，并实现 [AccountCredentialRevoker](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/credential/AccountCredentialRevoker.java)，供用户管理和个人中心按账号撤销全部凭证。同一账号的凭证共用一个 Redis Hash，键包含账号摘要。每份凭证使用独立的随机串，字段名由 `session:` 或 `ticket:` 加随机串摘要组成。

- [签发脚本](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/resources/lua/admin/issue-login-credential.lua) 仅写入新字段，用 Redis 7.4 的 `HEXPIRE` 设置独立有效期，设置失败时删除刚写入的字段。正式会话默认 8 小时，票据默认 5 分钟。
- Redis 读写故障由存储层转换为 [ServiceUnavailableException](../../framework/backend/web/index.md#服务暂不可用)。Bearer 过滤链通过 `HandlerExceptionResolver` 复用 Web Starter 的异常响应，返回 `5003`，不附加认证挑战头。凭证失效仍按 `4001` 处理。
- 账号停用、重置密码或逻辑删除成功后，在事务提交前撤销该账号的全部令牌和票据。Redis 操作失败会触发数据库回滚。登录事务未提交时尽力清理刚签发的凭证。
- 验密成功且失败计数清零成功后，才可发待确认票据。正式签发令牌前，在同一事务内按账号读取时的版本更新 UTC 最近登录时间和请求 IP。停用和签发通过账号行的条件写入确定先后顺序。
- 密码错误时返回认证失败，事务正常提交已记录的失败次数。清零成功后，最近登录信息按回写的版本号更新。
- 确认时先读取票据与账号版本，再由[票据消费脚本](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/resources/lua/admin/consume-login-ticket.lua)原子检查并删除有效票据，然后检查账号、锁定时间、候选身份及当前有效性。票据已消费但最近登录更新遇到版本冲突时，返回 `4001`，需要重新登录。 [账号锁定规则](#登录失败与锁定) · [权限身份规则](../rights/sys-rights.md#权限身份)

## 登录配置

通过应用 Profile 的 YAML 覆盖默认的失败阈值、计数窗口、锁定时长、票据和会话有效期。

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

## 认证审计

登录成功、认证失败和主动登出由[登录日志](../logging/sys-login-log.md)独立采集。登出时原子取回并撤销会话，只有实际撤销的请求产生一条登出日志。认证失败的内部原因不返回登录页。

`LoginController` 和 `ILoginFacade` 通过请求内的 [LoginAuditContext](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/system/domain/audit/LoginAuditContext.java) 传递审计信息。`LoginFacade` 采集已识别的账号和失败原因，由 `LoginAuditConvert` 填充已确认的身份信息。`LoginAuditAdvice` 处理最终响应，日志实体由日志模块创建。
