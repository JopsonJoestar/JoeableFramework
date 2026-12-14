# 系统角色业务规则

角色表结构见 [Admin 建表 SQL](../_database/joeable-admin-schema.sql)。

## 角色维护

- 默认顶级角色编码为 `ADMINISTRATOR`，代码使用 `SecurityConstant.ADMINISTRATOR`。
- 应用校验角色编码和名称必填。角色编码用于角色检查，创建后固定。编码查重包含逻辑删除的记录。同一编码的并发创建须串行完成查重和写入，直至事务提交。
- 每个角色至多有一个父角色，根角色的 `parent_id` 为空。设置父角色时，应用校验父角色存在且未删除，并拒绝指向自身或下级角色。删除角色前先处理其未删除的子角色。

## 管理页面

新增时省略 `sortNo`、`enabled` 分别取 0、true。显式传 `null` 校验失败，`0` 和 `false` 按原值保存。

`/rights/sys-role` 下的 `GET /tree`、`GET /get-by-id` 和 `POST /create`、`POST /update-by-id`、`POST /enabled`、`POST /delete-by-id` 按操作逐项授权，例如 `Admin:Rights:SysRole:Tree` 和 `Admin:Rights:SysRole:UpdateById`。树接口按排序号和 ID 返回可见节点，客户端按 `parentId` 组树。

超级管理员维护全部普通角色，内置根角色受保护。调整上级前检查父链无环且新上级已有目标角色的全部授权。普通管理员可查看本角色和直接下级，只能维护直接下级，不能调整上级。删除前须处理子角色、身份和授权。停用仅影响直接使用该角色的身份。

角色编码重复返回 `4102`，上级不存在返回 `4004`，形成循环返回 `4111`，新上级授权不足返回 `4022`。修改或启停版本冲突返回 `4103`，删除存在依赖返回 `4104`，删除未命中返回 `4004`，新增零行返回 `5101`。

## 逐级授权

- 上下级关系确定逐级分配的对象。普通角色使用 `sys_role_auth` 中明确分配给自己的有效资源，只能将本角色已有的有效资源分配给直接下级。 [角色授权规则](sys-role-auth.md)
- `LoginUserDetails` 使用 `sysRoleCode` 表示当前角色编码，`sysRoleName` 用于显示，权限集合使用当前角色有效资源的权限码。数据范围由当前权限身份决定。 [Joeable 鉴权](../../../joeable-starter-modules/_document/security.md) · [权限身份规则](sys-rights.md)

## 验收用例

- 二级角色获授库存查询后，可以向直接下级分配库存查询。三级角色取得自己的授权后，登录时加载该资源的权限码。
- 尝试把角色挂到自身或任一下级角色时，应用拒绝保存。
