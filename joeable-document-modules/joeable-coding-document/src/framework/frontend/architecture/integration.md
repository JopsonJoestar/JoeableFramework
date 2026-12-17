# 应用初始化与框架接入

ECWMS 在创建 Vue 应用之前先确定偏好设置和存储空间。页面首次渲染时，表单适配、国际化、用户状态和路由都应已就绪。

## 启动顺序

```text
main.ts       生成命名空间 → 初始化偏好 → 加载 bootstrap
bootstrap.ts  注册组件与表单 → 创建应用 → 加载语言 → 初始化状态
              → 注入字典数据源 → 安装路由和动效 → 挂载 #app
```

[应用入口](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/main.ts) 使用应用命名空间、版本和运行环境区分本地偏好。若修改偏好默认值后界面没有变化，先核对浏览器是否已保存同一命名空间的用户设置。存储规则见[浏览器存储](../packages/cache.md)。

## 接入组件与样式

[bootstrap.ts](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/bootstrap.ts) 引入通用样式和 Antdv Next 适配样式。`initComponentAdapter()` 和 `initSetupVbenForm()` 在创建应用之前完成，业务表单可以使用注册过的组件名。使用表格时从[应用适配层](../components/vxe-table.md)导入。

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
