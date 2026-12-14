# 系统用户业务规则

用户表结构见 [Admin 建表 SQL](../_database/joeable-admin-schema.sql)。

## 管理范围

用户管理页左侧组织树通过 `GET /rights/sys-org/options` 获取，使用用户分页权限。选择组织时传 `sysOrgId`，查询该组织及下级的账号。选择「未分配身份」时传 `unassigned=true`，两项互斥。分页以账号为单位，多个身份只计一行。

- 超级管理员可管理所有账号。普通管理员须有对应操作权限，不能管理自己。目标账号的每一个未删除身份都须属于当前组织或下级、当前角色的后代，且基础数据范围和额外组织不超出授予范围。停用身份同样参与检查。越界账号不出现在分页结果中，直接操作返回 `4003`。
- 没有未删除身份的账号只对超级管理员和具备相应权限的创建人可见。新增成功后可在[权限身份](sys-rights.md)抽屉分配组织、角色及数据范围。
- 修改资料、启停、重置密码和删除账号与身份维护使用相同的 `SERIALIZABLE` 隔离级别。管理范围校验、账号写入和关联数据处理在同一事务内完成。锁竞争返回业务码 `4109`，不自动重试。创建账号使用默认隔离级别，登录保留 `READ_COMMITTED`。
- 删除账号时先校验管理范围，再按请求 ID 查询账号。未找到时返回 `4004`。使用查询返回的账号主键逻辑删除账号、查找关联身份并撤销凭证，避免请求 ID 的大小写差异导致 Redis 撤销遗漏。关联身份及额外组织明细在同一事务内逻辑删除。

## 账号维护

- 应用在写入前校验登录账号、显示名称和密码散列等必填字段。
- 创建时按账号列的比较规则检查未删除记录（`deleted = 0`），包含停用账号。逻辑删除后允许用同一账号重建，原用户记录保留。两个同名请求并发查重且均未发现已有记录时，可能各自插入一条记录。
- `enabled` 表示管理员设置的启停状态。
- 停用、重置密码、逻辑删除均在数据库写入成功后、事务提交前撤销该账号的全部 Redis 登录令牌和待确认票据。Redis 清理失败时数据库事务回滚，返回业务码 `5003`。如果撤销请求已发出但等待响应超时，Redis 仍可能执行删除。此时账号数据保留，旧凭证失效后需重新登录。账号写入未命中时不会发起撤销。 [系统登录](sys-login.md)
- `sysUserCode` 创建后固定。账号去除首尾空白后保存，保留原大小写。

### 写入规则

- 新增和重置密码时，通过 `@Password` 校验只写字段 `sysUserPwd`。密码至少 8 个 Unicode 码点，UTF-8 编码最多 72 字节，不能为纯空白。保留首尾空白，不要求字母、数字或符号组合。校验通过后 Facade 使用 `PasswordEncoder` 编码，`sys_user_pwd` 仅保存散列。
- 新增时由 Starter 生成 UUID 主键，并填充空的 `version=0`、`deleted=0` 和审计字段。`SysUserConvert` 设置 `loginFailCount=0`，并将缺省的 `enabled` 映射为 `true`。
- 资料编辑合并字段后直接调用 `updateById`，由 MyBatis-Plus 的 `@Version` 匹配服务端读取的旧版本并递增。历史记录的 `version` 为 `NULL` 时，`updateById` 跳过乐观锁。
- 启停和重置密码由 `updateFieldsById` 按旧版本匹配并递增版本。旧版本缺失时更新零行，接口按版本冲突返回 `4103`。
- 完整编辑允许修改显示名称、手机号、邮箱和备注。新增和编辑时，手机号、邮箱和备注按请求原值保存，省略或传 `null` 时保存为 `NULL`。启停和重置密码分别更新状态和密码散列。
- 新增和编辑的邮箱均可选。空字符串 `""` 按原值保存。纯空格或其他格式错误的邮箱返回业务码 `4000`。
- 删除请求只传 `sysUserId`，通过 MyBatis-Plus 按 ID 逻辑删除，更新时间沿用删除填充。已删除用户从列表和详情排除，同名重建使用新用户 ID。
- 密码不符合策略、字段校验失败或分页筛选条件互斥时，接口在调用 Facade 前返回 `4000`，字段提示见 [Core 参数校验](../../../joeable-starter-modules/_document/core.md#参数校验)。
- 账号重复返回 `4102`，资料修改版本冲突返回 `4103`。查不到有效用户或删除零行返回 `4004`。新增零行、关联身份或额外组织删除失败返回 `5101`，关联写入失败回滚整个事务。

## 接口契约

接口使用 `/<业务模块>/<业务对象>/<操作>`，系统用户的类级路径为 `/rights/sys-user`。路径段统一小写，多词用短横线连接。查询走 GET，写入走 POST。

所有操作遵循 [Core 标准响应](../../../joeable-starter-modules/_document/core.md#标准响应)，HTTP `200` 下按 `code` 判断结果。通过请求头 `Authorization: Bearer <accessToken>` 认证并按方法上的 `@HasPermission` 鉴权。`ADMINISTRATOR` 沿用管理员放行规则。普通角色须逐项授权，分页权限不包含详情或写入。无有效会话返回 `4001`，缺少权限返回 `4003`。 [首个管理员初始化](../../../joeable-website-modules/joeable-ecwms-website/_docker/README.md#首个管理员)

| 接口 | 请求 | 成功响应 | 权限码 |
| --- | --- | --- | --- |
| `GET /rights/sys-user/page` | 必填 `page`、`pageSize`，可选 `sysUserCode`、`sysUserName`、`enabled`、`sysOrgId`、`unassigned` | `R<PageResult<SysUserRow>>` | `Admin:Rights:SysUser:Page` |
| `GET /rights/sys-user/get-by-id` | 查询参数 `sysUserId` | `R<SysUserDetail>`，用户详情 | `Admin:Rights:SysUser:GetById` |
| `POST /rights/sys-user/create` | `sysUserCode`、`sysUserName`、`sysUserPwd`，可选手机号、邮箱、备注和启用状态 | `R<String>`，保存后回填的 `sysUserId` | `Admin:Rights:SysUser:Create` |
| `POST /rights/sys-user/update-by-id` | `sysUserId`、`sysUserName`，完整更新手机号、邮箱和备注 | `R<String>`，已编辑用户的 `sysUserId` | `Admin:Rights:SysUser:UpdateById` |
| `POST /rights/sys-user/enabled` | `sysUserId`、`enabled` | `R<Boolean>`，`data` 为保存后的启停状态，`false` 表示停用成功 | `Admin:Rights:SysUser:Enabled` |
| `POST /rights/sys-user/reset-pwd` | `sysUserId`、新的 `sysUserPwd` | `R<Void>`，`code=0` 且 `data` 为空 | `Admin:Rights:SysUser:ResetPwd` |
| `POST /rights/sys-user/delete-by-id` | 查询参数 `sysUserId` | `R<Void>`，`code=0` 且 `data` 为空 | `Admin:Rights:SysUser:DeleteById` |

按 ID 操作时，`sysUserId` 必填且不能为纯空白，最多 32 个字符，无 UUID 格式限制。缺失必填查询参数返回 `4101`，提交空白或超长 ID 返回 `4000`。

删除调用示例为 `POST /rights/sys-user/delete-by-id?sysUserId=<用户ID>`。

分页须显式传入正整数 `page` 和 `pageSize`。缺少任一参数或参数值无效时返回业务码 `4000`。账号精确匹配，名称模糊匹配。结果按创建时间和用户 ID 降序。

## 代码组织

- Admin 共用配置、常量和枚举放在 `common`。本功能位于 `modules.rights`，业务领域内部按 `controller`、`facade`、`service`、`mapper` 和 `domain` 分包。
- HTTP 入口命名为 `SysUserController`。Facade 与 Service 分别使用 `ISysUserFacade`、`ISysUserService` 和同名职责实现。Entity 使用 `SysUser`，Mapper 使用 `SysUserMapper`，持久化条件由 Service 封装。
- Controller 和 Facade 对同一动作使用同名方法。分页、详情、新增、编辑、删除、重置密码和启停分别使用 `doPageGrid`、`doGetById`、`doCreate`、`doUpdateById`、`doDeleteById`、`doResetPwd` 和 `doEnabledById`。
- `ISysUserService` 继承 `ICrudService<SysUser>`，复用 `getOptById`、`save`、`updateById` 和 `deleteById`。单笔查询返回 `Optional<SysUser>`，分页返回 `PageResult<SysUser>`，写入返回 `boolean`。界面编辑将资料字段合并到查询所得实体，再由 Facade 调用 `updateById` 并处理写入结果。
- `SysUserService.listPage(SysUserPageQuery)` 使用 [SysUserMapper.xml](../src/main/resources/mapper/rights/SysUserMapper.xml) 的分页查询。分页和按 ID 管理共用范围条件。启停和重置密码复用 `updateFieldsById`，由 Wrapper 逐列设置允许写入的值。账号代码和密码散列的实体更新策略为 `NEVER`。密码散列配置为 `select = false`，由登录查询显式读取，重置时使用 Wrapper 写入。
- 输入放 `domain.dto.param`，命名为 `SysUserPageQuery`、`SysUserCreateParam`、`SysUserUpdateParam` 或具体动作加 `Param`。输出放 `domain.dto.result`，列表使用 `SysUserRow`，详情使用 `SysUserDetail`。
- `modules.rights.convert` 下的 `SysUserConvert` 使用 MapStruct 映射创建、编辑、列表和详情字段。创建和编辑分别声明允许写入的字段。Facade 负责密码编码和写入编排。
- Servlet Website 配置数据源和 Redis 并引入 Admin 后，用户管理组件及 HTTP 路由自动注册。扫描范围和两种 `@Mapper` 的用法见 [Admin 组件注册](../../../joeable-starter-modules/_document/security.md#admin-组件注册)。

## 本地验收

使用 JDK 21 从仓库根目录运行 `mvn -B -pl ':joeable-ecwms-website' -am test`。`SysUserControllerTest` 在免数据库环境中验证请求参数和响应。

验证 MySQL 查询、写入和事务行为时，在独立的 Compose 项目中部署 Website、MySQL 和 Redis，再通过应用接口执行对应的验收用例。 [Docker 部署后验收](../../../joeable-website-modules/joeable-ecwms-website/_docker/README.md#部署后验收)

## 登录失败与锁定

- 按用户 ID 记录密码失败次数。默认从首次输错起 15 分钟内连续失败 5 次时，第 5 次立即触发 30 分钟锁定。阈值、计数窗口和锁定时长由应用配置。
- `login_fail_start` 记录当前计数窗口的起点，`login_fail_count` 为空时按 0 处理。`login_locked_until` 为空表示未锁定。锁定期间拒绝登录，重复尝试不延长锁定时间。
- 锁定到期后，下次尝试重新计数。未锁定的计数窗口到期时，也从下一次尝试重新计数。密码通过时清零失败次数，清空窗口起点和锁定时间。正式签发会话时更新 `last_login_time` 和 `last_login_ip`。
- 失败次数、锁定状态和最近登录信息通过 `updateFieldsById` 匹配旧版本，成功后递增版本并填充更新审计。计数写入冲突时按最新状态重新计算，事务提交后再返回认证失败。
