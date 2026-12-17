# 角色管理

角色决定一组可分配的功能。不同组织可以共用同一角色，角色树约束管理员可以维护的岗位和授权对象。设置组织数据范围时使用[权限身份](./sys-rights.md)。

## 管理范围

[初始化脚本](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/_database/joeable-admin-init-data.sql) 仅在空库预置一个根角色，编码为 `001`，名称为「超级管理员」，`parent_id` 为空。仅 `SecurityConstant.ADMINISTRATOR` 精确匹配该编码，`001001` 等后代均为普通角色。禁止编辑、停用或删除根角色。

| 操作 | 普通管理员 | 超级管理员 |
| --- | --- | --- |
| 查询角色树 | 本角色和直接下级 | 全部可见角色 |
| 创建角色 | 只能在本角色下创建 | 可选择任一有效路径下的上级 |
| 编辑和启停 | 仅直接下级 | 普通角色 |
| 删除 | 仅直接下级，检查关联 | 普通角色，检查关联 |

`SysRoleScope` 用父级主键和编码路径判断直接上下级。[身份分配](./sys-rights.md#用户管理中的权限身份)可以选择多级下级，本角色的身份只读。删除使用串行化事务检查未删除的子角色、身份及授权。

## 管理页面

接口按操作独立授权。树接口按排序号和 ID 返回节点，页面使用 `parentId` 组树。

| 接口 | 用途 | 权限码 |
| --- | --- | --- |
| `GET /rights/sys-role/tree` | 查询可见层级 | `Admin:Rights:SysRole:Tree` |
| `GET /rights/sys-role/get-by-id` | 查询单个角色 | `Admin:Rights:SysRole:GetById` |
| `POST /rights/sys-role/create` | 在指定上级下创建角色 | `Admin:Rights:SysRole:Create` |
| `POST /rights/sys-role/update-by-id` | 修改角色资料 | `Admin:Rights:SysRole:UpdateById` |
| `POST /rights/sys-role/enabled` | 启用或停用角色 | `Admin:Rights:SysRole:Enabled` |
| `POST /rights/sys-role/delete-by-id` | 检查依赖并删除 | `Admin:Rights:SysRole:DeleteById` |

新增提交 `parentId`、`sysRoleName` 及可选的排序号、启用状态和备注。服务端以数据库中的上级原始主键建立关联，自动生成编码。新增或编辑时显式提交 `sysRoleCode` 返回 `4000`，包括显式传入 `null`。

新增时省略 `sortNo`、`enabled` 分别取 0、true。显式传 `null` 校验失败，`0` 和 `false` 按原值保存。

角色名称必填，最多 100 个字符，备注最多 500 个字符。编辑时按 `sysRoleId` 提交名称、排序号和备注，启停时提交 `sysRoleId` 和 `enabled`。页面只读显示编码与上级，提交时省略这两个字段。提交同一上级的 ID 时，UUID 比较忽略大小写。指定不同上级返回 `4022`。编辑与启停使用普通事务，停用仅影响直接使用该角色的身份。

## 分配编码

编码分配与[组织编码](./sys-org.md#组织编码管理)遵循同一套规则。例如，在 `001002` 下首次创建角色，得到 `001002001`。编码按字符串保存，保留前导零，上级和编码在创建后固定。

新增时在 `SERIALIZABLE` 事务内按上级角色主键取历史最大编码并保存，`uk_sys_role_code_deleted` 保证未删除角色编码唯一。只有同级历史最大序号达到 `999` 后，才复用最小可用编号。停用仍占号。同一编号重新分配时使用新主键，必须重新分配身份和资源。

### 异常处理

上级不存在返回 `4004`，上级或同级编码异常返回 `5103`，超过 16 级返回 `4112`，同级序号用尽返回 `4113`。分配冲突或锁竞争返回 `4109`，不自动重试。修改或启停版本冲突返回 `4103`，删除存在依赖返回 `4104`，删除未命中返回 `4004`，新增零行返回 `5101`。

## 逐级授权

- 上下级关系确定逐级分配的对象。普通角色使用 `sys_role_auth` 中明确分配给自己的有效资源，只能将本角色已有的有效资源分配给直接下级。 [角色授权规则](./sys-role-auth.md)
- `LoginUserDetails` 使用 `sysRoleCode` 表示当前角色编码，`sysRoleName` 用于显示，权限集合使用当前角色有效资源的权限码。数据范围由当前权限身份决定。 [Joeable 鉴权](../../framework/backend/security/index.md) · [权限身份规则](./sys-rights.md)

验证角色层级时，使用具有三级关系的普通角色。中间角色可以维护其直接下级，无法把自己未获授的资源分配给下级。停用中间角色后，检查直接使用它的身份和使用子角色的身份，两者应独立判断。
