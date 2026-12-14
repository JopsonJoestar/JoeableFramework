# 系统角色授权业务规则

表结构见 [Admin 建表 SQL](../_database/joeable-admin-schema.sql)。

## 资源生效

- `sys_role_auth` 中每条记录通过 `sys_role_id` 和 `sys_res_id` 将一个菜单或按钮明确授予一个角色。应用校验角色和资源主键必填及关联记录有效。
- `ADMINISTRATOR` 默认拥有所有已注册资源树的有效资源。网页导航显示网页树的全部有效菜单。
- 普通角色仅加载明确分配给当前登录角色的有效资源。菜单和按钮逐项授权，导航根据已授权菜单补齐有效父目录。功能权限来自资源的权限码，数据范围由当前权限身份决定。 [资源树规则](sys-res.md) · [权限身份规则](sys-rights.md)

## 分配与撤回

- 超级管理员向二级角色分配有效资源。二级及以下角色以当前登录身份的角色为准，只能将本角色已有的有效资源分配给自己的直接下级。
- 沿 `sys_res` 父链回溯根标识确定[所属资源树](sys-res.md#资源树与层级)。批量保存时只处理所选资源树的授权记录。
- 应用按 `sys_role_id` 和 `sys_res_id` 查重，查重范围为未删除记录。撤回授权时逻辑删除对应记录。
- 先撤下级，再撤上级。下级仍持有同一资源时，应用拒绝撤回上级的该项授权。授权和撤回的校验与写入在同一事务内完成，涉及同一角色链的并发变更须串行执行。

## 授权抽屉

- `GET /rights/sys-role-auth/tree-options` 按 `SysResTreeEnum` 声明顺序返回 `code`、`label` 和网页树标记 `website`。需要 `Admin:Rights:SysRoleAuth:Tree`，超级管理员直接放行。加载权限码时计入全部已注册的根，网页导航只读取网页树。
- `GET /rights/sys-role-auth/tree` 接收 `sysRoleId` 和 `treeCode`，权限为 `Admin:Rights:SysRoleAuth:Tree`。返回可展示的 `children`、当前已授予的 `grantedIds` 和允许新增的 `selectableIds`。停用资源及受停用上级影响的资源仅可保留或撤回。
- `POST /rights/sys-role-auth/save` 接收 `sysRoleId`、`treeCode` 和该树最终勾选的 `sysResIds`，权限为 `Admin:Rights:SysRoleAuth:Save`。目录只用于展示。服务端重新核对当前身份和可分配范围，再提交增删差异。空数组表示撤回该树全部可撤销权限，下级仍持有待撤销的授权时整批拒绝并返回 `4104`。授予或撤回写入零行时返回 `5101`，整笔事务回滚。

## 验收用例

- 超级管理员只向二级角色「仓库主管」分配库存查询。仓库主管可将库存查询分配给三级角色「仓管员」，尝试分配库存调整时应用拒绝。仓管员取得自己的库存查询授权后才能使用该资源。
- 仓管员仍持有库存查询时，应用拒绝撤回仓库主管的库存查询授权。先撤回仓管员的授权，再撤回仓库主管的授权。
- 同一角色可分别配置 `SYS_RES_WEB_TREE` 的用户管理和 `SYS_RES_PDA_TREE` 的扫码查询。保存 `SYS_RES_WEB_TREE` 的授权时，只比较和更新该树内的授权记录。扫码查询通过 `SYS_RES_PDA_TREE` 的授权单独维护。
