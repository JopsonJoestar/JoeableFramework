# 开发第一个管理功能

本节以 Admin 用户管理为例，演示如何按用户代码查询用户、修改启用状态，再刷新列表核对结果。在[接入该功能的 Website 环境](../../ecwms/deployment/docker.md#构建与启动)中，准备一个可管理账号的管理员和一个用于启停的普通测试账号。保留可登录的管理员。

从 `joeable-logical-admin` 定位业务代码，从 `apps/ecwms/src` 定位页面和请求。Website 负责把两者打成可运行的应用。在仓库根目录执行 `mvn -B -pl :joeable-logical-admin -am test` 验证后端逻辑。涉及应用装配时，再执行 `mvn -B -pl :joeable-ecwms-website -am test`。页面联调前按[本地开发](../frontend/architecture/index.md#本地开发)将代理指向同一套 Website。

## 1. 确定数据和操作边界

[建表脚本](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/_database/joeable-admin-schema.sql) 中的 `sys_user` 保存用户代码和启用状态。`sys_rights` 保存账号在各组织的工作身份。停用一个账号影响其全部身份。只调整某个岗位时，使用[权限身份](../../admin/rights/sys-rights.md)。

| 任务 | 服务端接口 | 操作权限 |
| --- | --- | --- |
| 查询人员 | `GET /rights/sys-user/page` | `Admin:Rights:SysUser:Page` |
| 启用或停用 | `POST /rights/sys-user/enabled` | `Admin:Rights:SysUser:Enabled` |

这两项操作分别授权。普通角色还须在总组织持有账号管理资格才能改变账号状态。

## 2. 从实体到 Service

在 [rights 业务域](https://github.com/JopsonJoestar/JoeableFramework/tree/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights) 中找到 `SysUser`、`SysUserMapper` 和 `SysUserService`。实体映射表和主键，继承 `CrudEntity` 的审计、逻辑删除及版本字段。Mapper 提供表级访问，Service 负责组织查询与写入。

分页时按用户代码等值、用户名称包含、启用状态组合筛选，按创建时间和主键倒序返回。只修改启用状态时，使用[局部更新](../backend/mybatis-plus/write.md#局部更新)。

```java
@Override
public boolean updateEnabledById(SysUser sysUser, Boolean enabled) {
    return updateFieldsById(sysUser, fields -> fields.set(SysUser::getEnabled, enabled));
}
```

## 3. 组织一次完整写入

[SysUserController](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/controller/SysUserController.java) 校验操作权限与请求参数。前端提交目标用户主键和启用状态，服务端从当前会话确定操作者。

[SysUserFacade](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/modules/rights/facade/impl/SysUserFacade.java) 在同一个数据库事务中检查账号管理范围、读取目标用户并调用 Service。停用成功时，在事务提交前撤销该账号的会话和待确认票据。查询不到用户与更新发生版本冲突的处理方式见[用户管理](../../admin/rights/sys-user.md#账号维护)。

## 4. 接入列表与按钮

在[用户接口](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/api/rights/sys-user/index.ts) 中声明请求，使用应用的 `requestClient` 处理标准响应。页面可以直接取得业务数据。

```ts
import { getSysUserPage } from '../../../api/rights/sys-user';

const result = await getSysUserPage({ page: 1, pageSize: 20, enabled: true });
```

[用户列表](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/rights/sys-user/index.vue) 把 `result.items` 和 `result.total` 交给[分页表格](../frontend/components/vxe-table.md#连接服务端分页)。每行由 `actionsFor(row)` 返回两组操作，交给 [JoeTableAction](../frontend/components/joeable.md#joetableaction)。以「停用」为例，沿着操作入口检查一次请求。

1. 从列表行的 `enabled` 判断显示「停用」还是「启用」。启停放在 `dropdownActions` 中，用户从「更多」打开。
2. `useSysRights()` 提供 `hasPermission` 和 `canModifyAccount`。前者检查启停权限，后者检查账号管理资格并排除本人。符合条件才显示操作。
3. 在页面的 `confirmChange` 中弹出确认框。用户确认后，用列表中的 `sysUserId` 和目标状态调用 `setSysUserEnabled`。取消时不发请求。
4. 等待请求成功，再调用 `grid.query()`。停用成功返回 `false`，表示账号已停用。请求失败由[请求客户端](../../ecwms/development/requests.md)处理。

下面是启停菜单项的配置。页面已从 `@joeable/ui` 导入 `JoeTableActionItem` 类型，`confirmChange` 复用同一套确认和刷新逻辑。

```ts
function statusAction(row: SysUserRow): JoeTableActionItem {
  const action = row.enabled ? 'disable' : 'enable';
  return {
    key: action,
    type: action,
    text: $t(`common.action.${action}`),
    auth: 'Admin:Rights:SysUser:Enabled',
    ifShow: canModifyAccount(row.sysUserId),
    onClick: () => confirmChange(row, action),
  };
}
```

### 在表单中引用文件

以需要一个附件的表单为例，选择文件后调用[通用上传函数](../../ecwms/development/index.md#上传文件)，把返回的 `sysFileId` 赋给表单的附件字段。保存时，在业务事务内校验新增的引用。

```java
sysFileFacade.validateReference(fileId, SysFileUploadOptions.DEFAULT);
```

校验成功后再写入业务表。多个附件用 [validateReferences](../../admin/basedata/sys-file.md#保存业务关联) 批量检查。个人中心的头像有固定格式和尺寸要求，使用[头像专用入口](../../admin/system/sys-profile.md#头像与文件)，共用同一个存储实现。

## 5. 注册资源并验收

在[权限管理资源](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/resources/rights.json)中，用户管理菜单关联列表组件，操作按钮各有权限码。内置资源的发现和导入方式见[动态菜单与内置资源](../../ecwms/development/resources.md)。给测试角色分配菜单与操作，再用对应身份登录。

| 场景 | 应观察到的结果 |
| --- | --- |
| 只有用户分页和详情权限 | 能打开列表和查看详情，「更多」中没有启停入口 |
| 获准停用其他普通账号 | 响应 `code = 0`、`data = false`，刷新后显示停用 |
| 多个事务并发修改同一行 | 若保存时版本不匹配，返回 `4103`，重新加载后再决定如何处理 |
| 再次启用测试账号 | 启用后仍需重新登录，已撤销的会话不会恢复 |

用测试账号先登录，再由管理员停用该账号。核对列表、`sys_user.enabled` 和原会话的访问结果。按操作时间、模块「系统用户」和操作「启停用户」查找[操作日志](../../admin/logging/sys-log.md)。保留测试账号、最终状态及日志，便于按[用户管理验收步骤](../../admin/rights/sys-user.md#本地验收)复查。
