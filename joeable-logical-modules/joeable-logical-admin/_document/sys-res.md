# 系统资源树业务规则

表结构见 [Admin 建表 SQL](../_database/joeable-admin-schema.sql)。

## 资源树与层级

每个 Website 独立维护资源。同一个 Website 的网页后台和 PDA 共用 `sys_res`，各自从对应的根标识开始组树。

| 枚举项 | 资源树编码 | 显示名称 | 首层资源的 `parent_id` |
| --- | --- | --- | --- |
| `WEBSITE` | `website` | 网页后台 | `d1befa03c79ca0b84ecc488dea96bc68` |
| `PDA` | `pda` | PDA | `e40a1c78080249df994eaedb833d0434` |

- `SysResTreeEnum.getCode()` 提供资源树编码，`getLabel()` 提供显示名称。`getId()` 返回编码的 UTF-8 MD5，使用 32 字符的小写十六进制表示。编码投入使用后固定，新增资源树时增加枚举项。 [资源树枚举](../src/main/java/com/joeableframework/admin/common/enums/SysResTreeEnum.java)
- 首层资源的 `parent_id` 填所属树的根标识。子资源的 `parent_id` 填同树父资源的 `sys_res_id`。根标识保留给首层资源作为父级标识。
- 组树时用根标识匹配 `parent_id` 取首层，再按父子关系逐级展开。查询单条资源时，沿父链回溯到根标识确定所属树。
- 移动资源时比较原资源和目标父级的根标识。移动到首层时，目标父级直接取根标识。应用拒绝跨树挂载，以及挂到自身或下级形成循环。目录和菜单可以位于首层，按钮须挂在菜单下。

## 组树示例

- `WEBSITE.getId()` → 系统管理（目录） → 用户管理（菜单） → 新增用户（按钮）。
- `PDA.getId()` → 库存管理（目录） → 库存查询（菜单） → 扫码查询（按钮）。

## 类型与授权

| 类型 | 用途与必填配置 |
| --- | --- |
| `FOLDER` | 目录，可挂下级目录和菜单 |
| `MENU` | 页面，必填路由名称和路径。`WEBSITE` 菜单还须填写组件 |
| `BUTTON` | 菜单下的操作，必填权限码 |

- 菜单可配置页面访问权限码。后端 `@HasPermission`、资源 `permission` 和前端使用相同的四段式权限码，例如 `Admin:Rights:SysUser:Create`。菜单和按钮分别授权。 [权限码命名](../../../.agents/skills/joeable-coding-guide/references/backend.md#功能权限码) · [Joeable 鉴权](../../../joeable-starter-modules/_document/security.md)
- 应用校验资源名称、类型和各类型的必填字段。路由名称在同树的未删除资源中唯一。查重时按路由名称查询未删除的候选资源，再沿父链比较根标识。
- 权限码在同一 Website 的所有资源树中查重，包含已删除记录。路由名称和权限码的查重与写入均按业务键串行，直至事务提交。
- 停用目录或菜单后，其子树停止参与导航组装和权限加载。
