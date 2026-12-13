# ECWMS 权限管理

按[前端工作区说明](../../README.md)启动应用，部署方按[首个管理员](../../../../joeable-website-modules/joeable-ecwms-website/_docker/README.md#首个管理员)准备管理员身份。

1. 使用 `ADMINISTRATOR` 身份登录，进入「超管运维 → 资源管理」。该入口是静态路由，空资源表也可以使用。
2. 选择「网页后台 → 导入 JSON → 内置配置 → 权限管理」，点击「导入」查看结果。关闭成功结果后刷新资源树和菜单。无需运行菜单初始化 SQL。
3. 在「权限管理」中维护组织、角色和用户。通过角色的「资源授权」分别勾选页面和操作，通过用户的「权限身份」配置组织、角色和数据范围。普通角色只看到获授的页面。
4. 操作权限在下一次请求生效。其他已登录用户可整页刷新菜单，收到权限不足响应时应用也会重新加载授权。

菜单和按钮独立授权。需要在页面修改资料时，同时勾选「查看」和「修改」。维护用户身份需先勾选「权限身份」，再勾选所需的身份操作。分配角色资源需同时勾选「查看授权」和「保存授权」。

## 扩展资源

资源管理和角色授权从 [资源树选项接口](../../../../joeable-logical-modules/joeable-logical-admin/_document/sys-role-auth.md#授权抽屉) 加载树列表。JSON 的 `treeCode` 必须与选项编码一致。网页后台使用 `SYS_RES_WEB_TREE`，手持终端使用 `SYS_RES_PDA_TREE`。未配置翻译的选项显示服务端名称。

在 [src/resources/](src/resources/) 下按业务模块维护 JSON，参照 [rights.json](src/resources/rights.json)。内置配置由构建工具自动发现。管理员也可直接选择与当前资源树匹配的本地 JSON。网页菜单组件路径相对 `src/views`，以 `/` 开头并省略 `.vue`，抽屉等内部组件放在页面的 `components` 目录。

导入只补充缺失资源。遇到冲突时整批取消，请按结果中的资源路径和原因修正配置。连接中断时先刷新资源树核对结果。更新已有资源请使用资源管理的修改功能。详见[导入规则](../../../../joeable-logical-modules/joeable-logical-admin/_document/sys-res.md#json-导入)及[逐级授权](../../../../joeable-logical-modules/joeable-logical-admin/_document/sys-role-auth.md)。
