# 组织管理

组织树定义人员的工作归属，也为业务查询提供组织路径。建模时需要区分两个标识。组织主键用于关联身份和上级，组织编码用于按层级查询数据。

## 公司与部门

- 应用校验组织名称和类型必填，并按父级分配组织编码。`sysOrgType` 与 `sys_org_type` 共用 `SysOrgTypeEnum` 的编码，使用 `C` 表示公司，使用 `D` 表示部门。
- [初始化脚本](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/_database/joeable-admin-init-data.sql) 预置唯一总组织，编码 `001`，类型 `C`，`parent_id` 为空。公司可挂下级公司和部门，部门可挂下级部门。
- 新增组织时，应用校验父级存在且未删除，并且父子类型匹配。删除组织前先处理其未删除的子组织。

## 管理页面

客户端按 `parentId` 将可见节点组树，同级按排序号和 ID 排列。

| 接口 | 用途 | 权限码 |
| --- | --- | --- |
| `GET /rights/sys-org/tree` | 读取可见节点 | `Admin:Rights:SysOrg:Tree` |
| `GET /rights/sys-org/get-by-id` | 读取组织详情 | `Admin:Rights:SysOrg:GetById` |
| `POST /rights/sys-org/create` | 指定类型与上级，生成组织编码 | `Admin:Rights:SysOrg:Create` |
| `POST /rights/sys-org/update-by-id` | 修改名称、排序号和备注 | `Admin:Rights:SysOrg:UpdateById` |
| `POST /rights/sys-org/enabled` | 提交目标启用状态 | `Admin:Rights:SysOrg:Enabled` |
| `POST /rights/sys-org/delete-by-id` | 检查关联后逻辑删除 | `Admin:Rights:SysOrg:DeleteById` |

新增时省略 `sortNo`、`enabled` 分别取 0、true。显式传 `null` 校验失败，`0` 和 `false` 按原值保存。

新增组织必须提供 `parentId`，包括超级管理员。总组织可编辑名称、排序号和备注，禁止启停或删除。普通管理员仅维护当前组织及下级，不可停用或删除当前所属组织。组织存在未删除下级、权限身份或额外组织关联时拒绝删除。删除事务还会检查 Website 注册的 `SysOrgReference`。ECWMS 按组织编码检查客户，按组织主键检查仓库，任一业务引用仍存在时返回 `4104`。

新增时提交 `parentId`、`sysOrgType` 和 `sysOrgName`。名称最多 100 个字符，备注最多 500 个字符。编辑时提交 `sysOrgId`、名称、`sortNo` 和备注，启停时提交 `sysOrgId` 和 `enabled`。

### 管理边界

[SysOrgScope](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/authorization/SysOrgScope.java) 按登录组织的有效路径确定管理范围。普通管理员登录组织或角色编码缺失、非法或不属于 `001` 根路径时，组织树、身份组织选项和组织维护返回 `4003`。目标编码非法时，树和选项不展示该组织，直接维护返回 `4003`。全部数据权限和额外组织均不扩大管理层级。

超级管理员可查看和停用编码异常的组织，在异常父级下创建组织返回 `5103`。组织维护保留历史记录，身份分配选项只列出路径合法的组织。

### 停用对身份的影响

- 停用和启用均使用 `SERIALIZABLE` 事务。停用成功后，直接属于该组织的身份暂时失效，身份记录及其指向其他组织的额外授权保留。下级组织的状态和授权保持不变。
- 停用时先更新组织状态，再按数据库返回的 `sys_org_id` 逻辑删除指向该组织的所有未删除[额外授权](./sys-rights.md)，包括已停用身份的授权。没有匹配明细也可停用。状态更新失败时不撤销，撤销发生异常时整个事务回滚。
- 重新启用后，账号、角色和身份都有效时，直属身份恢复可用。已撤销的额外授权不会恢复。

## 组织编码管理

例如在总组织下创建两个部门，分别得到 `001001` 和 `001002`。在第二个部门下创建子部门，首个编码为 `001002001`。

组织与[角色](./sys-role.md)共用 [HierarchyCodeAllocator](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/hierarchy/HierarchyCodeAllocator.java)，复用 [Data Scope](../../framework/backend/data-scope/index.md) 的路径校验。路径最多 16 级，首段固定为 `001`，后续每段取 `001` 至 `999`。同级编码必须在同一个父路径后恰好追加一段。

### 分配顺序

在 `SERIALIZABLE` 事务中，用数据库返回的上级主键查询同级历史最大编码，包括已逻辑删除的记录。写入 `parent_id` 时保留上级原始主键。树节点关联和当前组织保护按 UUID 忽略大小写匹配。

| 同级记录 | 生成方式 |
| --- | --- |
| 没有记录 | 追加 `001` |
| 最大序号小于 `999` | 在最大序号上加一，已删除最大号也不回退 |
| 最大序号等于 `999` | 校验未删除同级的全部路径后，从小到大找第一个空号。停用仍占号 |

`uk_sys_org_code_deleted` 约束有效编码唯一。复用编码的组织具有独立主键，登录日志保留原快照，原身份和额外授权不会恢复。

### 失败处理

| 业务码 | 触发条件 |
| --- | --- |
| `4110` | 父子组织类型不匹配 |
| `5103` | 上级编码异常，或同级历史最大编码、回填时读取的同级编码不合法。通过「上级组织编码异常」或「同级组织编码异常」定位 |
| `4112`、`4113` | 超过 16 级，或同级 999 个序号均被占用 |
| `4109`、`4103` | 并发分配冲突或锁竞争，修改或启停时的版本冲突 |
| `4104`、`4004` | 删除仍有依赖的节点，或删除未命中 |
| `5101` | 新增未写入记录 |

## 组织数据范围

- 业务表的 `sys_org_code` 保存该记录的所属组织编码。仅本部门按当前登录组织编码等值匹配。
- 编码复用后，原路径的业务数据仍按编码参与范围判断。例如新组织复用 `001002`，具备相应权限的用户在仅本部门范围内可查看原 `001002` 的数据，在本部门及下级范围内还可查看原 `001002001` 等下级数据。
- 本部门及下级按当前登录组织的编码前缀匹配。例如 `sys_org_code LIKE '001%'` 匹配 `001` 和其下级，包含原路径下的历史业务数据。 [Joeable 数据权限](../../framework/backend/data-scope/index.md)

复用编码的组织有独立主键。计算下级最大编号时只读取新父级的子节点，首个子级从 `001` 开始。组织树先按路径前缀查询，再逐条验证。账号分页与组织选项分开读取。

## 验收用例

- 新增时未提供有效上级主键返回 `4000`，不会创建第二个根。可以在公司下创建公司或部门，在部门下创建部门。
- 尝试把公司挂到部门下，或更改已有组织的父级时，应用拒绝保存。
- 同级已有 `001001`、`001002`、`001003`，删除中间号或最大号后均分配 `001004`。历史最大编码达到 `001999`，且 `001003` 和 `001008` 已释放时，先分配 `001003`。
- 同一父级并发创建时，所有成功记录的编码均不重复。上级为 `001000`，或上级为 `001` 但历史最大编码为 `002001`、`001001001` 时，创建失败且不写入。
- 当前组织是 `001001` 时，部门及下级范围包含 `001001` 和 `001001001`，不包含同级的 `001002`。
