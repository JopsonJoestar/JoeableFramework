# 国际化与语言资源

先根据文案的使用范围选择语言文件，再在页面中调用对应的翻译键。业务人员维护的资源名称和字典名称直接使用服务端返回值。

## 选择语言文件

[应用入口](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/src/locales/index.ts) 合并三个公共包和本应用的语言入口，使用 Vben 的 `createMessageLoader` 按语言加载 JSON，文件名自动成为第一级键。Day.js、Antdv 和 VXE 的语言包由应用适配器切换。

| 文件 | 收录内容 | 调用示例 |
| --- | --- | --- |
| [common.json](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/src/locales/langs/zh-CN/common.json) | 跨页面操作、字段、状态和提示，分为 `action`、`field`、`status`、`message` | `$t('common.action.save')` |
| [account.json](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/src/locales/langs/zh-CN/account.json) | 登录、个人中心和共用账号字段 | `$t('account.profile.title')` |
| [admin.json](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/locales/langs/zh-CN/admin.json) | Admin 管理功能，按业务对象分组 | `$t('admin.sysDict.title')` |
| [ecwms.json](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/locales/langs/zh-CN/ecwms.json) | 应用品牌、登录页标题、工作台与仓库提示 | `$t('ecwms.workspace.shortcuts')` |

报表中心的 `designer.json` 位于 `packages/business/designer/src/locales/langs/`。各包使用不同文件名，按同一相对路径提供中英文版本。页面从 `@joeable/core/locales` 引入 `$t`。

## 添加页面文案

- 在 [zh-CN](https://github.com/JopsonJoestar/JoeableFramework/tree/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/locales/langs/zh-CN) 和 [en-US](https://github.com/JopsonJoestar/JoeableFramework/tree/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/locales/langs/en-US) 维护 ECWMS 的文案。公共文案在所属包的同名语言目录中维护。同步更新两种语言的键及插值参数。新增业务对象使用小驼峰组名，无需新增文件。文件内部从第二级键开始。
- 同一含义的通用文案共用一个键。注意区分动作和状态，例如 `common.action.enable` 和 `common.status.enabled`。Vben 也使用 `common`，避免覆盖框架已有键。

例如数据字典页面的标题使用 `$t('admin.sysDict.title')`。在两种语言的 `admin.json` 内维护 `sysDict.title`，文件中无需再套一层 `admin`。

### 动态键与插值

- 动态键保留后端编码，包括 `admin.sysRes.tree.SYS_RES_WEB_TREE`、`admin.sysLoginLog.events.LOGIN_SUCCESS` 和 `admin.sysLoginLog.reasons.ACCOUNT_LOCKED`。未知资源树沿用服务端名称。
- 编辑语言文件时保持插值参数名称一致，例如 `$t('common.action.copy', { field })`。

## 验证语言切换

[语言资源测试](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/tests/locales.test.ts) 检查全部已注册语言文件的中英文结构和参数。修改动态键时还需验证对应的菜单、表单或抽屉在两种语言下的显示。

以登录日志为例，分别检查两种语言的事件名称、失败原因和复制提示。授权检查和事件筛选始终使用业务编码。
