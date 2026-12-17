# 动态菜单与内置资源

网页菜单要同时具备可用的页面组件、已登记的资源和有效的角色授权。只创建 Vue 文件时，业务页面不会自动出现在导航中。

## 注册页面

以[内置用户管理菜单](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/resources/rights.json)为例，以下字段决定页面如何进入路由。

```json
{
  "sysResName": "用户管理",
  "sysResType": "MENU",
  "routeName": "SysUser",
  "routePath": "/rights/sys-user",
  "component": "/rights/sys-user/index",
  "permission": "Admin:Rights:SysUser:Page",
  "routeMeta": {
    "icon": "lucide:users"
  },
  "sortNo": 10
}
```

这是一个菜单节点的字段示例。完整导入文件还要包含 `treeCode` 和根节点数组 `children`。组件路径对应 `src/views/rights/sys-user/index.vue`。弹窗和抽屉放在所属页面的 `components/` 目录。

- 目录缺少名称或路径时，前端用资源 ID 生成路由标识和路径。页面组件以 `/` 开头，相对应用的 `src/views`，省略 `.vue`。
- ECWMS 只加载已注册的业务视图。展示配置只取 `icon`、`hideInMenu` 和 `keepAlive`，标题取资源名称。未部署对应组件的菜单不注册。

[生成动态菜单](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/router/menu.ts)时，前端按父目录拼接相对路径。若名称或完整路径占用[网页保留路由](../../admin/rights/sys-res.md#网页保留路由)，前端跳过该节点。目录被跳过时，下级也不会注册。排查菜单缺失时，除角色授权外，还要检查上级目录和个人中心、工作台等本地入口是否重名或路径重合。

## 选择资源树

资源管理和角色授权通过 [`useSysResTrees()`](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/hooks/use-sys-res-trees.ts) 分别从[资源树选项接口](../../admin/rights/sys-role-auth.md#授权抽屉)加载选项。资源管理优先选中网址中 `treeCode` 指定的有效资源树。两个页面默认选择网页后台，若没有网页后台则选择首项。未配置翻译的选项显示服务端名称。

JSON 的 `treeCode` 必须与选项编码一致。网页后台使用 `SYS_RES_WEB_TREE`，手持终端使用 `SYS_RES_PDA_TREE`。

## 导入内置配置

在 [src/resources/](https://github.com/JopsonJoestar/JoeableFramework/tree/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/resources) 下按业务模块维护 JSON，参照 [rights.json](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/resources/rights.json)。构建时自动发现内置配置，部署内嵌前端时需要重新打包 Website。弹窗按当前树的 `treeCode` 筛选配置，按选项顺序合并各自的 `children`。没有内置配置时自动切换到本地文件。每次只能选择一个匹配当前树的本地 JSON 文件，大小不超过 2 MB。

已有节点按匹配规则跳过，展示差异并保留配置。只要一处冲突，整批都不会写入。具体规则见 [Admin 资源导入](../../admin/rights/sys-res.md#json-导入)。

导入成功后在[角色管理](../../admin/rights/sys-role-auth.md)中分配菜单和操作按钮。若使用者仍看不到入口，依次检查上级目录状态、菜单授权、[登录上下文](../../admin/system/sys-login.md#登录上下文)和部署包中的页面组件。

### 日志菜单

「日志管理」内置配置分别指向 `/logging/sys-log/index` 和 `/logging/sys-login-log/index`。重新导入时只补齐缺失节点。两个菜单和各自的「查看详情」按钮需分别授权，详情抽屉不登记为菜单。

## 离线图标

- 固定业务图标优先从 `@vben/icons` 按需导入 Lucide 组件。动态图标使用 `lucide:名称`，例如 `lucide:warehouse`。品牌、头像、插画和控件内部图标各自独立维护。
- 资源管理通过 [JoeIconSelect](../../framework/frontend/components/joeable.md#joeiconselect) 选用、搜索和清空图标。目录和菜单使用 `routeMeta.icon`。保存后刷新菜单，列表、详情、导航和工作台快捷入口使用同一配置。未选择时留白。
- [应用适配器](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/adapter/icons.ts) 把预设别名映射到 Lucide。Vite 仅在 ECWMS 中将动态渲染入口指向离线实现。未知编码或外部图片地址不加载，编辑时可重新选择或清空。JSON 导入会在提交前提示不支持的图标所在的资源路径。

验证离线渲染时，运行图标及资源测试，再在禁用缓存和外部网络访问的浏览器中检查菜单与图标选择器。

## 系统内置页面

`apps/ecwms/src/views/system/` 存放 ECWMS 的系统内置页面，包括登录认证（`authentication`）、异常提示（`fallback`）和个人中心（`profile`）。

[路由配置](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/router/access.ts)将系统内置页面目录排除在业务页面之外，资源管理的菜单组件列表不会显示这些页面。
