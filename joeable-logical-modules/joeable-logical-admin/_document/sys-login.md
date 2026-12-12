# 系统登录与登出

登录入口位于 `modules.system`。`LoginController` 将请求交给 `LoginFacade`。Facade 在 `READ_COMMITTED` 事务内按请求中的账号原值读取状态和版本，再由专用 `AuthenticationManager` 调用 `DaoAuthenticationProvider` 验密。登录写入匹配验密前读取的账号版本。 [Spring Security 接入](../../../joeable-starter-modules/_document/security.md)

## HTTP 接口

| 请求 | 成功返回 |
| --- | --- |
| `POST /system/login/sign-in`，JSON 提交 `sysUserCode` 和 `sysUserPwd` | 一个可用身份时，`data.status` 为 `AUTHENTICATED`，返回 `accessToken` 和有效秒数 `expiresIn` |
| 同一账号有多个可用身份 | `data.status` 为 `SELECT_RIGHTS`，返回一次性 `loginTicket` 及 `rightsOptions`。每项为 `SysRightsDetail`，含 `sysRightsId` 和用户、角色、组织各自的 ID、编码与名称 |
| `POST /system/login/sign-in`，JSON 提交 `loginTicket` 和 `sysRightsId` | 核对票据、账号与当前有效身份后返回 `AUTHENTICATED` |
| `POST /system/login/sign-out`，通过 `Authorization: Bearer <accessToken>` 提交令牌 | 删除当前会话并返回 `R<Void>`。格式有效的令牌已到期或已删除时，重复调用返回成功 |

账号或口令无效、账号停用或锁定，以及票据不可用时返回 HTTP `401` 和业务码 `2000`。没有可用身份，或确认的身份无法使用时返回 `403 / 2001`。密码登录遇到版本冲突时重新读取并验密，最多尝试 5 次，耗尽返回 `409 / 3002`。Redis 故障时返回 `503 / 5001`，登录事务回滚。

历史账号的 `version` 为 `NULL` 时，旧版本等值匹配更新零行。密码登录按版本冲突重试，耗尽后返回 `409 / 3002`。票据确认在消费后返回 `401 / 2000`。

## 会话规则

- 每个会话独立过期。Redis 按账号保存令牌摘要及 `sysUserId`、`sysRightsId`，使用 Redis 7.4 的散列字段 TTL。账号停用时删除该账号的全部令牌和票据。
- 验密成功且失败计数清零成功后，才可发待确认票据。正式签发令牌前，在同一事务内按旧版本更新 UTC 最近登录时间和请求 IP。停用和签发通过账号行的条件写入确定先后顺序。
- 失败计数和最近登录信息通过 `updateFieldsById` 更新。Wrapper 显式写入各自的业务列，清零时窗口起点和锁定截止时间写入 `NULL`。写入成功后回写账号版本。
- 确认身份时先消费一次性票据，再校验账号和身份。票据已消费但最近登录更新遇到版本冲突时，返回 `401 / 2000`，需要重新登录。 [账号锁定规则](sys-user.md#登录失败与锁定) · [权限身份规则](sys-rights.md#权限身份)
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
