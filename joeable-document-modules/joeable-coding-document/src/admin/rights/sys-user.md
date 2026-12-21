# 用户管理

用户账号保存登录信息，一个账号可以在不同组织下拥有多个[权限身份](./sys-rights.md)。调岗时调整身份即可，原账号的资料、密码和头像继续共用。关联关系见[数据模型](../architecture/data-model.md)。

## 管理范围

持有分页权限的人员可以查询全部未删除账号，包括本人、跨部门和未分配身份的人员。查看详情、读取联系方式和写入账号分别授权。

| 操作 | 要求 |
| --- | --- |
| 查询列表或详情 | 分别检查分页和详情权限 |
| 查看联系方式、备注及登录信息 | 超级管理员或全局账号管理员 |
| 新增、编辑、启停、重置密码、删除 | 全局账号管理资格及对应操作权限，超级管理员按管理员规则放行 |
| 调整员工岗位 | [身份管理权限及可授予范围](./sys-rights.md#用户管理中的权限身份) |

- 账号跨组织共用。普通角色新增、修改、启停、重置密码和删除账号时，须在总组织 `001` 登录，具有「账号管理」`Admin:Rights:SysUser:ManageAll` 及对应操作权限。只有超级管理员可以把该资格授予直接下级，初始未授予普通角色。
- 所有人都通过个人中心维护本人资料和密码。管理页禁止改动本人账号或身份。普通管理员也不能修改具有未删除超级管理员身份的账号及其任一身份，即使该身份已停用。
- 超级管理员可维护其他管理员。停用、删除账号或身份时，按相同顺序在事务内锁定有效超级管理员。用户、总组织、根角色和身份均须启用且未删除，至少保留一个这样的账号。
- 账号管理资格不会赋予身份、角色或业务数据管理能力。部门调岗只调整[对应身份](./sys-rights.md#用户管理中的权限身份)。离职时由全局账号管理员停用整个账号，删除会同时清理所有组织的关联。

## 接口契约

请求使用 Bearer 令牌，方法权限在服务端检查。无有效会话返回 `4001`，缺少权限返回 `4003`。HTTP `200` 下按[业务状态码](../../framework/backend/core/result-codes.md)判断结果。

| 接口 | 请求 | 成功响应 | 权限码 |
| --- | --- | --- | --- |
| `GET /rights/sys-user/page` | 必填 `page`、`pageSize`，可选 `sysUserCode`、`sysUserName`、`enabled` | `R<PageResult<SysUserRow>>` | `Admin:Rights:SysUser:Page` |
| `GET /rights/sys-user/avatar` | 查询参数 `sysUserId`，可选 `thumbnail` | 当前头像的 PNG 图片流 | 已登录 |
| `GET /rights/sys-user/get-by-id` | 查询参数 `sysUserId` | `R<SysUserDetail>`，用户详情 | `Admin:Rights:SysUser:GetById` |
| `POST /rights/sys-user/create` | `sysUserCode`、`sysUserName`、`sysUserPwd`，可选手机号、邮箱、备注和启用状态 | `R<String>`，保存后回填的 `sysUserId` | `Admin:Rights:SysUser:Create` |
| `POST /rights/sys-user/update-by-id` | `sysUserId`、`sysUserName`，完整更新手机号、邮箱和备注 | `R<String>`，已编辑用户的 `sysUserId` | `Admin:Rights:SysUser:UpdateById` |
| `POST /rights/sys-user/enabled` | `sysUserId`、`enabled` | `R<Boolean>`，`data` 为保存后的启停状态，`false` 表示停用成功 | `Admin:Rights:SysUser:Enabled` |
| `POST /rights/sys-user/reset-pwd` | `sysUserId`、新的 `sysUserPwd` | `R<Void>`，`code=0` 且 `data` 为空 | `Admin:Rights:SysUser:ResetPwd` |
| `POST /rights/sys-user/delete-by-id` | 查询参数 `sysUserId` | `R<Void>`，`code=0` 且 `data` 为空 | `Admin:Rights:SysUser:DeleteById` |

按 ID 操作时，`sysUserId` 必填且不能为纯空白，最多 32 个字符，无 UUID 格式限制。缺失必填查询参数返回 `4101`，提交空白或超长 ID 返回 `4000`。

删除调用示例为 `POST /rights/sys-user/delete-by-id?sysUserId=<用户ID>`。

分页须显式传入正整数 `page` 和 `pageSize`。缺少任一参数或参数值无效时返回业务码 `4000`。用户代码 `sysUserCode` 精确匹配，用户名称 `sysUserName` 模糊匹配。结果按创建时间和用户 ID 降序。

### 列表与详情

| 返回模型 | 字段 |
| --- | --- |
| [SysUserRow](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/domain/dto/result/SysUserRow.java) | `sysUserId`、`sysUserCode`、`sysUserName`、`enabled`、`avatarFileId`、`sysUserMobile`、`sysUserEmail`、`lastLoginTime` 和审计字段 |
| [SysUserDetail](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/domain/dto/result/SysUserDetail.java) | 在列表字段基础上提供 `remark`、`lastLoginIp`、`loginLockedUntil` |

两个返回模型分别继承 [AuditResult](../../framework/backend/core/index.md#审计返回基类)，审计字段平铺返回。列表只查询账号表，统计总数时无需关联身份。

- 超级管理员和全局账号管理员可读取完整资料，包括 `createId`、`createName`、`createTime`、`updateId`、`updateName`、`updateTime`。
- 普通管理员只读取主键、用户代码、用户名称、启用状态、头像文件 ID 和创建时间。其他字段均为 `null`，不查询审计人姓名。
- 两种响应均不包含密码、版本或逻辑删除标记。新增和修改请求仅绑定可写业务字段，审计字段由服务端维护。

`SysUserFacade` 汇总当前页或详情的创建人和更新人 ID。`listDisplayByIds` 去空、去重后批量查询一次，全部为空时跳过查询。MapStruct 通过 `AdminNameContext` 和 `@SysUserName` 回显当前姓名。用户不存在或已逻辑删除时保留原 ID，姓名为 `null`。

### 读取当前头像

用账号主键请求 `GET /rights/sys-user/avatar?sysUserId=...`。任意已登录人员均可查看本人和其他账号的当前头像，无需用户分页、账号管理或文件预览权限。匿名请求返回 `4001`。

服务端从未删除的账号读取头像关联，再按文件主键核对未删除记录。创建人必须是该账号，目录为 `avatars/`，扩展名和媒体类型分别为 `png`、`image/png`，且没有分片上传标识或状态。账号不存在、未设头像、记录缺失或校验不符均返回 `4004`。客户端不能用文件主键指定旧头像或其他文件。普通文件仍走[文件管理](../basedata/sys-file.md#文件接口)的访问检查。

用户分页只读用户表。用户列表请求 `thumbnail=true` 获取 72 × 72 PNG 缩略图，未生成缩略图时返回账号当前的原头像。省略参数或传 `false` 读取原头像。列表按用户主键选择稳定的底色，取用户名称的首字，缺少名称时取账号首字。没有头像关联时跳过图片请求。本人复用登录上下文中同一文件的头像，其他行进入可视区域后再加载，最多并发 4 个请求。加载失败时保留文字头像。查询、翻页或行卸载时取消失效请求并释放行内创建的临时地址。

### 列表与行操作

[前端模型](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/api/rights/sys-user/model.ts)中的 `SysUserRow` 继承 `@vben/types` 的 `AuditResult`，`SysUserDetail` 扩展 `SysUserRow`。请求客户端解包后，`getSysUserPage` 返回 `PageResult<SysUserRow>`，`getSysUserById` 返回 `SysUserDetail`。[用户列表](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/rights/sys-user/index.vue)用 [JoeTableAction](../../framework/frontend/components/joeable.md#joetableaction) 根据每行数据生成操作。

| 操作 | 显示条件 | 数据来源 |
| --- | --- | --- |
| 查看 | 有详情权限，可修改时放入「更多」 | 按行主键请求详情，只展示有权读取的资料 |
| 修改 | 有详情和修改权限，可维护目标账号 | 先取详情回填表单，避免把列表中没有的备注覆盖为空 |
| 权限身份 | 有 `Admin:Rights:SysRights:List` 权限 | 从账号摘要取主键、用户代码和用户名称，抽屉独立请求身份及可管理范围 |
| 更多 → 删除 | 有删除权限，可维护目标账号 | 确认后用行主键提交 |
| 更多 → 启用或停用 | 有启停权限，可维护目标账号 | 按行状态决定目标值，确认后提交 |
| 更多 → 重置密码 | 有重置密码权限，可维护目标账号 | 用账号摘要打开表单，只提交主键和新密码，无需请求详情 |

列表的「用户名称」列包含头像与用户名称，本人名称旁标注「当前」。用户代码、状态和创建时间独立成列。桌面端横向滚动时固定用户名称和操作列。窄屏先显示用户名称和状态，用户代码等信息可以横向滚动查看。只有全局账号管理员和超级管理员能看到手机号、邮箱及最近登录列。可修改的行优先显示「修改」和「权限身份」，各项操作分别检查权限。

`canModifyAccount` 检查全局账号管理资格并排除本人。目标是否具有受保护的管理员身份、操作后是否仍有可用超级管理员，由后端校验。列宽不足时常用操作也会收入[更多菜单](../../framework/frontend/components/joeable.md#行内操作与更多菜单)。

[用户抽屉](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/rights/sys-user/components/sys-user-editor.vue)通过 `SysUserSave` 限定资料字段。新增时提交用户代码、密码和可选的启用状态，修改时携带用户主键。两种操作都保存用户名称、手机号、邮箱和备注。账号创建成功后，页面组合返回的主键、输入的用户代码和用户名称。只有同时具备身份列表和新增权限时，才提示立即分配身份。选择立即配置时，页面向身份抽屉传入 `assignOnOpen`。账号创建已经提交，后续身份请求失败只需重新加载或保存身份，不能重复创建账号。

## 账号维护

向 `POST /rights/sys-user/create` 提交以下字段。创建使用 [SysUserCreateParam](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/domain/dto/param/SysUserCreateParam.java)，修改资料使用 [SysUserUpdateParam](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/domain/dto/param/SysUserUpdateParam.java)。成功后读取 `data` 中的用户主键，用它为员工[分配身份](./sys-rights.md)。

| 字段 | 填写要求 |
| --- | --- |
| `sysUserCode` | 必填，最多 50 个字符。保存时去除首尾空白，保留大小写，创建后固定 |
| `sysUserName` | 必填，最多 100 个字符 |
| `sysUserPwd` | 必填，只写，按下方密码策略校验 |
| `enabled` | 可选，默认启用 |
| `sysUserMobile`、`sysUserEmail`、`remark` | 可选，分别最多 30、254、500 个字符 |

### 写入规则

- 创建账号使用普通 `@Transactional`，按数据源默认隔离级别完成查重和写入。按用户代码列的排序规则检查未删除记录（`deleted = 0`），包含停用账号。逻辑删除将 `deleted` 置为 `NULL`，允许反复使用同一用户代码重建账号，保留每次删除的记录。
- `uk_sys_user_code_deleted (sys_user_code, deleted)` 保证并发创建时最多保留一条未删除的同名账号。该索引冲突与查重命中均返回 `4102`。
- 新增和重置密码时，通过 `@Password` 校验只写字段 `sysUserPwd`。密码至少 8 个 Unicode 码点，UTF-8 编码最多 72 字节，不能为纯空白。保留首尾空白，不要求字母、数字或符号组合。校验通过后 Facade 使用 `PasswordEncoder` 编码，`sys_user_pwd` 仅保存散列。
- 新增时由 Starter 生成 UUID 主键，并填充空的 `version=0`、`deleted=0` 和审计字段。`SysUserConvert` 设置 `loginFailCount=0`，并将缺省的 `enabled` 映射为 `true`。
- 资料编辑合并字段后直接调用 `updateById`，由 MyBatis-Plus 的 `@Version` 匹配服务端读取的版本号并递增。记录的 `version` 为 `NULL` 时，`updateById` 跳过乐观锁。
- 启停和重置密码由 `updateFieldsById` 按读取时的版本号匹配并递增版本。读取时的版本号缺失时更新零行，接口按版本冲突返回 `4103`。
- 完整编辑允许修改用户名称、手机号、邮箱和备注。新增和编辑时，手机号、邮箱和备注按请求原值保存，省略或传 `null` 时保存为 `NULL`。启停和重置密码分别更新状态和密码散列。
- 新增和编辑的邮箱均可选。空字符串 `""` 按原值保存。纯空格或其他格式错误的邮箱返回业务码 `4000`。
- 删除请求只传 `sysUserId`，通过 MyBatis-Plus 按 ID 逻辑删除，更新时间沿用删除填充。已删除用户从列表和详情排除，同名重建使用新用户 ID。
- 密码不符合策略或字段校验失败时，接口在调用 Facade 前返回 `4000`，字段提示见 [Web 参数校验](../../framework/backend/web/index.md#参数校验)。
- 锁竞争返回 `4109`，不自动重试。资料修改版本冲突返回 `4103`。查不到有效用户或删除零行返回 `4004`。新增零行、关联身份或额外组织删除失败返回 `5101`，关联写入失败回滚整个事务。

修改资料、启停、重置密码、删除账号及身份维护使用 `SERIALIZABLE`。在同一事务内完成范围校验、账号写入和关联处理。

## 启用与停用

以停用账号为例，向 `POST /rights/sys-user/enabled` 提交用户主键和目标状态。

```json
{
  "sysUserId": "0123456789abcdef0123456789abcdef",
  "enabled": false
}
```

成功时，`data` 表示写入后的状态。下面的响应表示停用成功。

```json
{ "code": 0, "message": "调用成功", "data": false }
```

停用、重置密码、逻辑删除均在数据库写入成功后、事务提交前撤销该账号的全部 Redis 登录令牌和待确认票据。Redis 清理失败时数据库事务回滚，返回业务码 `5003`。如果撤销请求已发出但等待响应超时，Redis 仍可能执行删除。此时账号数据保留，旧凭证失效后需重新登录。账号写入未命中时不会发起撤销。 [系统登录](../system/sys-login.md)

### 删除与关联清理

删除账号时先校验管理范围，再按请求 ID 查询账号。未找到时返回 `4004`。使用查询返回的账号主键逻辑删除账号、查找关联身份并撤销凭证，避免请求 ID 的大小写差异导致 Redis 撤销遗漏。关联身份及额外组织明细在同一事务内逻辑删除。

## 代码组织

[权限管理业务域](https://github.com/JopsonJoestar/JoeableFramework/tree/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights)的 `domain.dto.param` 保存查询和写入参数，`domain.dto.result` 保存列表行与详情。`ISysUserFacade` 编排业务动作，`ISysUserService` 继承 `ICrudService<SysUser>` 处理表级访问。

| 请求动作 | Controller 和 Facade 入口 |
| --- | --- |
| 分页、详情 | `doPageGrid`、`doGetById` |
| 创建、编辑 | `doCreate`、`doUpdateById` |
| 启停、重置密码、删除 | `doEnabledById`、`doResetPwd`、`doDeleteById` |

从[用户管理开发示例](../../framework/getting-started/feature.md)定位各层代码。`SysUserConvert` 分别限定创建和编辑允许写入的字段。账号、密码散列的实体更新策略为 `NEVER`。密码散列配置 `select = false`，登录时显式查询，重置时使用 Wrapper 写入。

`SysUserFacade` 通过 [AccountCredentialRevoker](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/credential/AccountCredentialRevoker.java) 同步撤销凭证，使用数据库返回的用户主键。删除账号时，用户、权限身份和额外组织明细全部处理成功后才发起撤销。用户展示缓存仍在事务提交后清理。

## 本地验收

使用 JDK 21 从仓库根目录运行 `mvn -B -pl ':joeable-logical-admin' -am test`，独立验证 Admin 业务。`SysUserControllerTest` 使用 MockMvc 检查请求参数和响应，`SysUserFacadeTest` 验证账号创建的默认隔离级别、查重和写入顺序、唯一索引冲突及回滚。常规测试无需启动 MySQL 或 Redis。

涉及应用装配、用户名称缓存配置或安全过滤链时，运行 `mvn -B -pl ':joeable-ecwms-website' -am test`，同时验证 Website 和上游模块。

验证真实读写、事务和会话时，复用接入 Admin 的 Website 本地 Docker 环境。以 [ECWMS 部署后验收](../../ecwms/deployment/docker.md#部署后验收)为例，使用普通测试账号和具备相应操作权限的管理员，通过应用接口或页面执行操作。

1. 创建账号后记录返回的 `sysUserId`。按用户代码查询列表和详情，核对主键、启用状态以及数据库中的有效记录。
2. 给测试账号分配可用身份并登录。由管理员停用账号，核对 `data = false`、`sys_user.enabled` 和 Redis 中对应会话的撤销结果。使用原会话请求登录上下文应返回 `4001`。
3. 验证重新启用时，确认员工可重新登录、原会话仍然失效。保留最终状态和操作日志，记录用户主键及验证时间供复查。

验证并发创建时，使用尚未占用的测试账号，同时提交两次创建请求，确认请求实际重叠。对同名账号及排序规则判为相同的大小写变体，均应只有一条未删除记录。核对失败请求未留下额外写入，停用账号仍占用原名。验证逻辑删除和重建时，按主键区分各次创建的账号，检查已删除记录仍然保留。
