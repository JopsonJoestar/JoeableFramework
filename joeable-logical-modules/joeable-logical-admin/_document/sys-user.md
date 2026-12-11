# 系统用户业务规则

用户表结构见 [Admin 建表 SQL](../_database/joeable-admin-schema.sql)。

## 账号维护

- 应用在写入前校验登录账号、显示名称和密码散列等必填字段。
- 按未删除记录（`deleted = 0`）检查账号重复。逻辑删除后允许用同一账号重建，原用户记录保留。涉及同一账号的并发写入，查重和写入须串行处理，直至事务提交。
- `enabled` 表示管理员设置的启停状态。
- `sysUserCode` 创建后固定。账号去除首尾空白后保存，保留原大小写。

### 写入规则

- 新增和重置密码接收只写的 `sysUserPwd`。密码至少 15 个字符，UTF-8 编码至多 72 字节。Facade 通过现有 `PasswordEncoder` 编码，`sys_user_pwd` 保存散列。
- 新增和按 ID 删除在 Facade 写事务中获取同一个 MySQL 库级账号写入锁。查重使用账号列的比较规则，范围为 `deleted = 0` 的记录，包含停用账号。提交或回滚后在原 JDBC 连接上释放锁。取锁超时返回业务码 `4001`。
- 新增时由 Starter 生成 UUID 主键，并填充空的 `version=0`、`deleted=0` 和审计字段。`SysUserConvert` 设置 `loginFailCount=0`，并将缺省的 `enabled` 映射为 `true`。
- 编辑、启停及重置密码由服务端读取当前版本，MyBatis-Plus 校验并递增。两个请求读到同一版本时，后写入的请求返回 `3002`。启停和重置密码时，记录缺少版本也返回 `3002`，提示「记录版本无效，请检查数据」。版本字段由持久化层维护。
- 完整编辑写入显示名称、手机号、邮箱和备注。新增和编辑时，手机号、邮箱和备注按请求原值保存，省略或传 `null` 时保存为 `NULL`。启停和重置密码分别更新状态和密码散列。
- 新增和编辑的邮箱均可选。空字符串 `""` 按原值保存。纯空格或其他格式错误的邮箱返回 HTTP `400`。
- 删除请求只传 `sysUserId`，通过 MyBatis-Plus 按 ID 逻辑删除，更新时间沿用删除填充。已删除用户从列表和详情排除，同名重建使用新用户 ID。
- 密码不符合策略时返回 `1000`，账号重复及更新零行返回 `3002`。查不到有效用户或删除零行返回 `3001`，新增零行返回 `5000`。业务失败通过 HTTP `200` 和 `R.code` 表达。参数绑定及 Bean Validation 错误返回 HTTP `400`。

## 接口契约

接口使用 `/<业务模块>/<业务对象>/<操作>`，系统用户的类级路径为 `/rights/sys-user`。路径段统一小写，多词用短横线连接。查询走 GET，写入走 POST。

| 接口 | 请求 | 成功响应 |
| --- | --- | --- |
| `GET /rights/sys-user/page` | 必填 `page`、`pageSize`，可选 `sysUserCode`、`sysUserName`、`enabled` | `R<PageResult<SysUserRow>>` |
| `GET /rights/sys-user/get-by-id` | 查询参数 `sysUserId` | `R<SysUserDetail>`，用户详情 |
| `POST /rights/sys-user/create` | `sysUserCode`、`sysUserName`、`sysUserPwd`，可选手机号、邮箱、备注和启用状态 | `R<String>`，保存后回填的 `sysUserId` |
| `POST /rights/sys-user/update-by-id` | `sysUserId`、`sysUserName`，完整更新手机号、邮箱和备注 | `R<String>`，已编辑用户的 `sysUserId` |
| `POST /rights/sys-user/enabled` | `sysUserId`、`enabled` | `R<Boolean>`，`data` 为保存后的启停状态，`false` 表示停用成功 |
| `POST /rights/sys-user/reset-pwd` | `sysUserId`、新的 `sysUserPwd` | `R<Void>`，`code=0` 且 `data` 为空 |
| `POST /rights/sys-user/delete-by-id` | 查询参数 `sysUserId` | `R<Void>`，`code=0` 且 `data` 为空 |

按 ID 操作时，`sysUserId` 为必填的非空白字符串，服务端按传入值查找有效用户。

删除调用示例为 `POST /rights/sys-user/delete-by-id?sysUserId=<用户ID>`。

分页须显式传入正整数 `page` 和 `pageSize`。缺少任一参数或参数值无效时返回 HTTP `400`。账号精确匹配，名称模糊匹配。结果按创建时间和用户 ID 降序。

## 代码组织

- Admin 共用配置、常量和枚举放在 `common`。本功能位于 `modules.rights`，业务领域内部按 `controller`、`facade`、`service`、`mapper` 和 `domain` 分包。
- HTTP 入口命名为 `SysUserController`。Facade 与 Service 分别使用 `ISysUserFacade`、`ISysUserService` 和同名职责实现。Entity 使用 `SysUser`，Mapper 使用 `SysUserMapper`，持久化条件由 Service 封装。
- Controller 和 Facade 对同一动作使用同名方法。分页、详情、新增、编辑、删除、重置密码和启停分别使用 `doPageGrid`、`doGetById`、`doCreate`、`doUpdateById`、`doDeleteById`、`doResetPwd` 和 `doEnabledById`。
- `ISysUserService` 继承 `ICrudService<SysUser>`，复用 `getOptById`、`save` 和 `deleteById`。单笔查询返回 `Optional<SysUser>`，分页返回 `PageResult<SysUser>`，写入返回 `boolean`。Service 封装 `listPage`、`existsCode`、`updateEnabledById` 和 `updatePwdHashById`。界面编辑保存使用 `updateEntityById`，由 Facade 处理写入结果。
- `SysUserService.listPage(SysUserPageQuery)` 组装账号、名称、启停和排序条件，再调用通用分页方法。资料编辑复用带实体的 `update`，由 Wrapper 写入资料原值。账号查重在账号写入锁内执行 `FOR UPDATE` 当前读。
- 输入放 `domain.dto.param`，命名为 `SysUserPageQuery`、`SysUserCreateParam`、`SysUserUpdateParam` 或具体动作加 `Param`。输出放 `domain.dto.result`，列表使用 `SysUserRow`，详情使用 `SysUserDetail`。
- `modules.rights.convert` 下的 `SysUserConvert` 使用 MapStruct 映射创建、编辑、列表和详情字段。创建和编辑分别声明允许写入的字段。Facade 负责密码编码和写入编排。
- Website 配置数据源并引入 Admin 后，由 `AdminAutoConfiguration` 自动注册业务组件和 HTTP 路由。

## 本地验收

使用 JDK 21 从仓库根目录运行 `mvn -B -pl ':joeable-ecwms-website' -am test`。`SysUserControllerTest` 在免数据库环境中验证请求参数和响应。

验证 MySQL 查询、写入和事务行为时，在独立的 Compose 项目中部署 Website、MySQL 和 Redis，再通过应用接口执行对应的验收用例。 [Docker 部署后验收](../../../joeable-website-modules/joeable-ecwms-website/_docker/README.md#部署后验收)

## 登录失败与锁定

- 按用户 ID 记录密码失败次数。默认从首次输错起 15 分钟内连续失败 5 次时，第 5 次立即触发 30 分钟锁定。阈值、计数窗口和锁定时长由应用配置。
- `login_fail_start` 记录当前计数窗口的起点，`login_fail_count` 为空时按 0 处理。`login_locked_until` 为空表示未锁定。锁定期间拒绝登录，重复尝试不延长锁定时间。
- 锁定到期后，下次尝试重新计数。未锁定的计数窗口到期时，也从下一次尝试重新计数。登录成功时清零失败次数，清空窗口起点和锁定时间，并更新 `last_login_time` 和 `last_login_ip`。
- 对同一用户 ID 串行更新失败次数和锁定状态，事务提交后再返回认证失败。
