# 角色授权

将菜单和按钮分配给角色后，所有使用该角色的身份共享相同的功能授权。操作一棵资源树时，其他树的授权保持不变。

## 选择授权对象

`001` 角色可为二级角色分配有效资源。普通角色只能将自己已获得的有效资源授予直接下级。分配[权限身份](./sys-rights.md)可以跨多级选择下级角色，两种操作的层级要求不同。

「账号管理」`Admin:Rights:SysUser:ManageAll` 只允许超级管理员授出，普通角色即使持有也不能转授。[用户管理](./sys-user.md#管理范围)还要求普通角色使用总组织下的身份。

## 授权抽屉

打开抽屉后先取得可用资源树，再读取所选树中的已授予项和可分配项。保存时提交最终选择的完整集合。

| 接口 | 权限码 | 输入和结果 |
| --- | --- | --- |
| `GET /rights/sys-role-auth/tree-options` | `Admin:Rights:SysRoleAuth:Tree` | 按 `SysResTreeEnum` 声明顺序返回 `code`、`label` 和网页树标记 `website` |
| `GET /rights/sys-role-auth/tree` | `Admin:Rights:SysRoleAuth:Tree` | 查询参数 `sysRoleId`、`treeCode`。返回 `children`、`grantedIds` 和 `selectableIds` |
| `POST /rights/sys-role-auth/save` | `Admin:Rights:SysRoleAuth:Save` | 提交 `sysRoleId`、`treeCode` 和最终选中的 `sysResIds`，服务端复核身份和可授予范围 |

`grantedIds` 描述已授予项，`selectableIds` 描述允许新增的项目。目录仅用于展示。停用资源及受上级停用影响的资源只能保留或撤回。空数组表示请求撤回这棵树的所有授权。

例如某角色已获得「用户管理」和「新增用户」两项授权，保存时只提交「用户管理」的资源 ID，将撤回「新增用户」。如果直接下级仍持有该按钮，保存失败，两项授权都保留。

## 资源生效

- `sys_role_auth` 中每条记录通过 `sys_role_id` 和 `sys_res_id` 将一个菜单或按钮明确授予一个角色。应用校验角色和资源主键必填及关联记录有效。
- `001` 默认拥有所有已注册资源树的有效资源。网页导航显示网页树的全部有效菜单。
- 普通角色仅加载明确分配给当前登录角色的有效资源。菜单和按钮逐项授权，导航根据已授权菜单补齐有效父目录。功能权限来自资源的权限码，数据范围由当前权限身份决定。 [资源树规则](./sys-res.md) · [权限身份规则](./sys-rights.md)
- [SysRoleAuthService](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/service/impl/SysRoleAuthService.java) 按角色主键读取未删除授权的资源 ID，供登录菜单和授权管理判断当前角色拥有的资源。UUID 比较忽略大小写，保留原始主键。维护下级角色授权时仍读取目标角色的完整授权记录，以便按授权主键撤回。
- 修改资源权限码或删除资源时，由角色授权服务直接检查授权表。停用角色的未撤销授权仍阻止操作。删除请求命中残留授权且资源已经不存在时返回 `4004`。

## 分配与撤回

授权从上往下分配，撤回时从最下级开始。角色停用后，授权依赖仍然存在。

1. 按 `sys_app_id` 查询所选应用的资源，沿 `parent_id` 从根节点组树。授权树保留可达的停用节点，省略管理页的组件、展示配置和更新时间。
2. 查看和保存共用目标角色校验及组树逻辑。保存时一次性读取目标角色的现有授权。角色、资源和父级的已存 UUID 关联忽略大小写比较，提交的资源 ID 必须精确匹配返回的主键。
3. 将提交集合与已有集合比较，得到新增和待撤回的项目。用授权记录主键撤销，新增时使用数据库中的角色与资源原始主键。`uk_sys_role_auth_role_res_deleted` 保证未删除的关联唯一。撤回时 `deleted` 置为 SQL `NULL`，允许再次授权。
4. 所有检查和写入在同一事务中完成，同一角色链的并发变更须串行执行。下级仍持有待撤回项时返回 `4104`，并发命中唯一索引返回 `4109`，授权或撤回写入零行返回 `5101`。失败时整批回滚。

### 检查下级依赖

`sys_role_auth` 同时保存角色主键、角色编码和资源主键。查询授权和维护关联使用主键，角色编码用于定位直接下级。删除角色前须处理所有关联授权。

读取目标角色授权时只取授权主键和资源主键。用资源主键计算差集，按授权主键撤回，保留请求所属资源树之外的明细。

撤回时以目标角色编码为前缀，限定下级编码恰好多三位。按资源主键每批最多 1000 项，查询未删除的授权明细，使用 `idx_sys_role_auth_res_deleted_code (sys_res_id, deleted, sys_role_code)`。停用角色的授权仍参与检查。没有撤回项时跳过这一步，存在撤回项时全部批次通过后再写入。

授权保存逐项核对撤回和新增的影响行数。批量删除返回成功时可能仅有部分记录命中，[批量写入明细](../../framework/backend/mybatis-plus/batch.md#检查影响行数)也可能缺少精确行数。任何一个授权未按预期写入都应中止事务。
