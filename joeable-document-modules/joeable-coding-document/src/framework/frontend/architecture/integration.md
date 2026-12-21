# 应用初始化与框架接入

ECWMS 在创建 Vue 应用之前先确定偏好设置和存储空间。页面首次渲染时，表单适配、国际化、用户状态和路由都应已就绪。

## 启动顺序

```text
main.ts       生成命名空间 → 初始化偏好 → 加载公共启动函数和应用配置
application.ts 组合 Admin、Designer 与 ECWMS 的页面、资源和语言包
bootstrap.ts  注册组件与表单 → 创建应用 → 加载语言 → 初始化状态
              → 注入字典数据源 → 安装路由和动效 → 挂载 #app
```

[应用入口](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/main.ts) 使用应用命名空间、版本和运行环境区分本地偏好。若修改偏好默认值后界面没有变化，先核对浏览器是否已保存同一命名空间的用户设置。存储规则见[浏览器存储](../packages/cache.md)。

## 组装公共业务包

从 [ECWMS 应用配置](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/application.ts) 查看完整接入方式。各应用分别通过 `workspace:*` 依赖公共包，使用自己的命名空间、品牌、首页、接口地址和构建入口。公共包之间通过 `package.json` 的公开入口引用，应用的 `#/` 别名只在本应用内使用。

| 工作区包 | 对外能力 |
| --- | --- |
| `@joeable/core` | `defineApplication` 组合模块。`@joeable/core/bootstrap` 初始化登录、布局、路由、权限、字典数据源及组件适配。登录和个人中心的通用文案随包提供。 |
| `@joeable/admin` | `adminModule` 提供用户、组织、角色、身份、资源、字典、文件和日志页面。文件上传可通过 `@joeable/admin/files` 接入。 |
| `@joeable/designer` | `designerModule` 提供报表中心和受登录保护的独立预览路由。单据使用 `@joeable/designer/preview` 的 `useReportPreview()`。 |

`defineApplication` 的第一个参数提供品牌标题、登录表单标题、描述的翻译键和插图。ECWMS 的登录表单标题使用 `ecwms.app.loginTitle`。切换应用时只需提供本应用的品牌配置和语言资源。

每个模块声明可用于菜单的异步视图、受控路由、语言文件、内置资源和资源翻译键。`defineApplication` 在启动时拒绝重复的页面路径、语言文件和资源文件。菜单解析和资源编辑器共用 `pageMap` 派生的组件清单。内置资源仍由管理员选择导入，接入模块不会自动写库或改变角色授权。

保留 `mixed` 权限模式。会话根据 `GET /system/login/context` 的身份、菜单和权限码更新页面与按钮。公共包随所属应用构建，后端服务、用户和会话由对应 Website 管理。

## 接入组件与样式

[bootstrap.ts](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/src/bootstrap.ts) 引入通用样式和 Antdv Next 适配样式。`initComponentAdapter()` 和 `initSetupVbenForm()` 在创建应用之前完成，业务表单可以使用注册过的组件名。使用表格时从[应用适配层](../components/vxe-table.md)导入。

## 注入应用数据

应用初始化状态后，创建字典数据源并将它提供给页面组件。以下为启动函数片段。

```ts
const dictSource = createSysDictSource(getSysDictOptions);
app.provide(joeDictKey, dictSource);
```

[Joeable UI](../components/joeable.md) 只依赖数据源契约。字典选项的请求合并、缓存刷新和身份变化由应用负责。替换数据源时，验证首次加载、空选项、加载失败和重新登录四种情况。

## 从会话到页面

应用通过登录上下文取得身份、权限码和菜单。路由决定页面入口，操作权限决定按钮显示。请求被服务端拒绝时，页面按[接口请求与异常处理](../../../ecwms/development/requests.md)处理。要新增菜单，先确认页面已被[视图注册规则](../../../ecwms/development/resources.md)收录。

## 启动问题定位

| 现象 | 先检查 |
| --- | --- |
| 表单组件无法识别 | 适配器的注册名与表单 schema |
| 标题显示翻译键 | [语言文件](../../../ecwms/development/locales.md)的文件名、层级和插值 |
| 菜单存在但页面无法加载 | 资源组件路径、视图注册与打包内容 |
| 切换身份后仍显示其他人的选项 | 业务数据源和会话缓存的清理时机 |
