# 登录日志

登录日志用于核对一次认证或主动退出的结果。查询员工的登录轨迹时，按事件时间回溯 `sys_login_log`。账号上的最近登录时间只描述最近一次正式签发会话。

## 接入与授权

按[建表脚本](../architecture/data-model.md)准备日志表，在网页后台导入[日志管理资源](../rights/sys-res.md#json-导入)，分别授予「登录日志」和「查看详情」。获授权角色与超级管理员均能查询所有用户的事件。操作日志授权独立生效。

## 记录时机

登录请求通过入口校验后开始采集。登录事务完成、异常转换为业务响应后，按最终结果提交一次快照。多身份待选择、验密前的参数错误、会话自然过期、普通请求认证失败及日志查询均不产生记录。内部重试不单独记录。

| 事件编码 | 触发条件 |
| --- | --- |
| `LOGIN_SUCCESS` | 单身份或确认身份后成功签发正式会话，原因 `AUTHENTICATED` |
| `LOGIN_FAILURE` | 认证流程最终失败，记录业务返回码和内部原因，登录提示保持原样 |
| `LOGOUT` | 主动登出时 Redis 原子取回并删除有效会话，原因 `SIGNED_OUT`。重复登出或过期会话不重复记录 |

失败原因包括账号不存在、密码错误、账号停用或锁定、无可用身份、身份或票据失效、版本冲突、凭证服务不可用和系统异常。编码见 [LoginReasonEnum](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/common/enums/LoginReasonEnum.java)。完整原因仅在详情返回。票据确认时若最近登录更新遇到版本冲突，响应码为 `4001`，内部原因仍为 `VERSION_CONFLICT`。登录事务提交失败时按最终响应记录 `5199` 和 `SYSTEM_ERROR`。

按事件发生时可识别的信息记录用户代码、用户名称、用户 ID、权限身份 ID、组织及角色快照。无法确认的字段留空。登出时若身份已不可用，保留会话中的用户及权限身份 ID。查看历史记录不关联当前用户资料。

来源 IP 取 Servlet 请求的远端地址，代理部署时可能是代理 IP。客户端仅保存从请求头本地识别的浏览器、版本和操作系统，供排查参考。不保存原始请求头、密码、散列、令牌、票据或请求与响应正文。链路 ID 沿用 [TraceIdFilter](./sys-log.md#http-与后台任务)。

## 只读接口

| 请求 | 权限码 |
| --- | --- |
| `GET /logging/sys-login-log/page` | `Admin:Logging:SysLoginLog:Page` |
| `GET /logging/sys-login-log/get-by-id?sysLoginLogId=...` | `Admin:Logging:SysLoginLog:GetById` |

分页必传 `page`、`pageSize`。只返回未删除记录，先按事件时间倒序，再按主键倒序。

| 筛选项 | 匹配方式 |
| --- | --- |
| `userKeyword` | 用户代码或用户名称模糊匹配，用户 ID 精确匹配 |
| `sysOrgName`、`sysRoleName` | 按事件发生时的名称模糊匹配 |
| `loginIp`、`traceId` | 精确匹配 |
| `eventType` | 指定 [LoginEventTypeEnum](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/common/enums/LoginEventTypeEnum.java) 编码。响应使用 `loginEventType`，表列为 `login_event_type` |
| `startTime`、`endTime` | UTC 时间，格式 `yyyy-MM-dd HH:mm:ss`，含起始不含结束。可单独省略，同时设置时结束必须晚于起始 |

参数无效返回 `4000`，未登录返回 `4001`，无权查看返回 `4003`。详情未命中时返回 `4004`。

## 采集与写入

[LoginAuditAdvice](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/system/audit/LoginAuditAdvice.java) 从登录接口或异常处理方法的最终响应中确定业务码、事件和原因。它取出并移除请求中的审计上下文，补齐 UTC 时间、链路 ID 和客户端信息，再调用 [LoginAuditRecorder](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/system/audit/LoginAuditRecorder.java)。

[SysLoginLogRecorder](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/logging/recorder/SysLoginLogRecorder.java) 在请求线程中通过 `SysLoginLogConvert` 将审计上下文转换成独立的 `SysLoginLog` 实体。`sysLoginLogExecutor` 只接收保存该实体的任务，使用独立于操作日志的有界队列。刚完成的事件可能需要稍后刷新。转换异常、队列拒绝或写库失败时告警，登录登出结果不受影响。队列溢出、写入失败或进程退出可能造成记录缺失。

## 核对事件

1. 用有多个可用身份的账号登录。仅取得选择票据时，检查列表中没有登录成功事件。
2. 确认身份后，核对成功事件中的组织、角色与本次选择一致。
3. 主动退出后重复提交退出请求。只有实际撤销会话的请求会留下登出事件。
