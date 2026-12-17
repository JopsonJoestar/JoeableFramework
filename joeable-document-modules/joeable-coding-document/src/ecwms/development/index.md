# 应用开发指南

页面开发使用 Vite 连接本机 Website，交付前使用一体化 JAR 验证静态资源和同源接口。

## 启动开发环境

1. 确认 ECWMS 的本地 Docker 服务已就绪。首次使用或需要更新应用时，按[构建与启动](../deployment/docker.md#构建与启动)运行 Website 自带的脚本。日常开发也可以在已有 MySQL 和 Redis 的环境中[运行 JAR](../deployment/index.md#本机运行-jar)。
2. 在[前端工作区](../../framework/frontend/architecture/index.md#本地开发)安装依赖。默认代理目标为本机 `8080` 端口，连接 Compose 时将 `VITE_API_PROXY_TARGET` 指向 `http://127.0.0.1:18081`。
3. 在工作区运行 `pnpm dev:ecwms`，在浏览器访问 `http://localhost:5999/`。核对登录页和工作台能正常加载。

### 在同一环境中联调

前端页面开发时，Vite 代理目标应与 Website 脚本输出的宿主机地址一致。用浏览器检查请求实际发往哪套服务，避免把模拟数据或其他本机应用的结果当作 ECWMS 验收结果。

前后端完整流程使用本地 Docker 中的应用及依赖。前端资源或后端代码变更后，重新打包并更新 Website，直接从 Website 首页验证内嵌页面、同源请求和刷新后的结果。按[部署后验收](../deployment/docker.md#部署后验收)记录可复查的业务标识，保留服务和数据。

## 初始配置

使用超级管理员身份在「超管运维」导入[网页后台资源](./resources.md)，再同步[系统字典](../../admin/basedata/sys-dict.md#枚举同步)。首次导入后，为普通角色授予要访问的菜单和操作。

| 配置 | 页面与操作 |
| --- | --- |
| [权限管理](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/resources/rights.json) | 组织、角色、用户及账号管理资格。身份维护和角色授权分别使用抽屉。 |
| [基础资料](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/resources/basedata.json) | [文件管理](../../admin/basedata/sys-file.md)以及预览、下载、删除按钮。字典管理仍从超管入口访问。 |
| [日志管理](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/resources/logging.json) | [操作日志](../../admin/logging/sys-log.md)和[登录日志](../../admin/logging/sys-login-log.md)分别设置菜单与详情权限。 |

组织、角色和用户页面通过 [`useSysRights()`](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/hooks/use-sys-rights.ts) 读取当前登录身份、判断管理员角色和检查操作权限。后端负责接口鉴权。只有角色编码精确等于 `001` 时显示超管入口。

### 账号和权限身份

「账号管理」是独立的管理资格。通过内置权限管理资源登记后，按[用户管理](../../admin/rights/sys-user.md#管理范围)检查登录组织、资格和对应按钮权限。

用户分页仅按用户代码、用户名称和状态筛选。部门管理员查看基本资料，身份抽屉根据 `canCreate`、`manageable`、`readOnlyReason` 及对应按钮权限显示动作。跨范围身份隐藏，本角色或含越界授权的身份只读。仅有其他部门身份时仍可新增本部门下级身份。角色资源授权会影响所有使用该角色的组织。

## 前端业务目录

[权限页面](https://github.com/JopsonJoestar/JoeableFramework/tree/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/views/rights)与[权限接口](https://github.com/JopsonJoestar/JoeableFramework/tree/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/api/rights)按业务对象分目录。对象目录下的组件和工具按职责命名，例如 `components/editor.vue`、`components/import-modal.vue` 和 `utils/tree-util.ts`。组织、资源、角色、用户的菜单入口保留为各自的 `index.vue`。用户管理打开[权限身份抽屉](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/views/rights/sys-rights/components/drawer.vue)，角色管理打开[角色授权抽屉](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/views/rights/sys-role-auth/components/drawer.vue)。这两个抽屉没有独立的菜单入口。

权限管理和基础资料的接口方法使用动词和业务对象命名，例如 `getSysUserPage`、`saveSysRoleAuth` 和 `listSysDictItems`。资源树筛选和授权范围计算分别由[资源树工具](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/views/rights/sys-res/utils/tree-util.ts)和[角色授权工具](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/views/rights/sys-role-auth/utils/tree-util.ts)处理。组织和角色共用 [`buildTreeNodes()`](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/utils/tree-util.ts) 构建树节点。

## 接入业务页面

以用户管理为例，先确认 `src/api/rights/sys-user/` 的入参和响应类型，再在 `src/views/rights/sys-user/index.vue` 消费分页结果。新增功能时按以下顺序检查。

1. 在[接口请求](./requests.md)中处理返回值、字段错误和权限变化。
2. 注册[页面组件与菜单](./resources.md)，确认授权后能从导航进入。
3. 补齐[中英文文案](./locales.md)，使用普通角色检查页面、按钮和异常反馈。

## 保护编辑输入

使用 Vben 表单的业务抽屉或弹窗可复用 `#/hooks/use-editor-guard`。将 `useEditorGuard(form)` 返回的 `onBeforeClose` 交给弹窗，确认时调用 `submit`。保存函数只负责本次写入，成功回调负责通知列表刷新。

```ts
const guard = useEditorGuard(form);
const [Drawer, drawer] = useVbenDrawer({
  closeOnPressEscape: true,
  onBeforeClose: guard.onBeforeClose,
  async onConfirm(): Promise<void> {
    await guard.submit(drawer, saveRecord, () => emit('saved'));
  },
});
```

示例中的 `saveRecord` 接收表单值，按业务接口组装参数，校验或请求失败时不能吞掉异常。提交锁覆盖表单校验和写入。关闭前比较表单初始值和实际输入，恢复原值后直接关闭。适用于挂载时已设置初始值、使用显式保存的编辑表单。角色授权保留授权差异确认，文件上传保留取消上传流程。

## 刷新管理列表

### 分页与取消

用户、文件、操作日志和登录日志使用 `usePageQuery`。查询函数将 `signal` 传到请求客户端。以文件列表为例。

```ts
const { gridClass, proxyConfig, failed, loadingRows } = usePageQuery(
  (page, filters: FileFilters, signal) =>
    getSysFilePage(buildFileQuery(page, filters), signal),
);
```

在 `useVbenVxeGrid` 的顶层选项中传入 `gridClass`，让加载遮罩只覆盖表格数据区，查询和重置按钮仍可使用。用 `watch(loadingRows, (value) => grid.setLoading(value))` 同步加载状态。

在 `gridOptions` 中设置 `proxyConfig: proxyConfig((): FileFilters => grid.formApi.getLatestSubmissionValues())`。显式声明筛选类型，避免网格初始化时的循环类型推断。

VXE 在 `ajax.query` 执行期间会忽略普通翻页和重新查询。网络请求放在 `beforeQuery`，以便接收新的查询、取消上一次读取。首次加载使用表单初值，后续读取已提交的筛选条件。失效或失败时返回 `false`，只有有效请求进入 `query` 提交记录和总数。

修改和手动刷新调用 `grid.query()` 保留已提交的条件和页码。重置时清空条件并从第一页查询。删除导致页码越界时，补查最后一个有效页，沿用同一次请求的条件和取消信号。最新请求失败时清除旧行，使用 `failed` 显示重试入口。

### 树形页面和资源变更

组织与角色通过 `useTreeQuery` 加载数据。主动筛选展开匹配项和祖先，刷新按主键恢复有效分支，包括全部收起状态。失败时清空旧行，重试沿用上一次的展开记录。

资源保存、启停、删除或导入成功后先调用 `auth.initialize()`。返回 `false` 且会话仍有效时清空旧树，重试从登录上下文开始。权限变化时由重新挂载的页面加载。上下文成功但树查询失败时只重试树查询。上述重试均不重复提交写入。

### 字典与日志

字典编辑器保存后返回所属字典 ID、编码和操作类型。明细变更调用 `source.refresh(dictCode)` 刷新选项，仅在所属字典仍选中时重读明细。新增或修改字典刷新主表分页，修改后同一张卡片保留已加载的明细。

两类日志抽屉通过 `views/logging/use-log-detail.ts` 的 `useLogDetail` 加载详情、重试读取和复制链路 ID。展示字段和事件含义由各抽屉维护。

## 上传文件

从应用文件接口导入上传函数。每次选择一个文件，得到文件 ID 后随业务表单提交。

```ts
import { uploadSysFile } from '#/api/basedata/sys-file';

const result = await uploadSysFile(file);
form.fileId = result.sysFileId;
```

第二个参数可传 `{ signal: controller.signal, onProgress }`。进度表示已发送的请求比例，达到 100% 后仍需等待成功响应。用户取消或组件卸载时调用 `controller.abort()`，取消请求不会撤销服务端已完成的上传。

[文件管理](../../admin/basedata/sys-file.md#文件接口)的缩略图、预览和下载分别通过带登录身份的客户端取流。业务表单只保存文件 ID。富文本需要持久化图片访问方式时由业务配置 `imageUpload`，正文中不保存临时 Blob 地址或访问凭据。

## 行操作布局

表格的可用空间会随侧栏、抽屉和分栏变化。[useTableActions](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/hooks/use-table-actions.ts) 测量表格的外层容器，返回操作列宽度 `actionWidth` 和行内操作上限 `maxVisible`。在[表格的操作插槽](../../framework/frontend/components/vxe-table.md#表格行操作)中使用 [JoeTableAction](../../framework/frontend/components/joeable.md#joetableaction)。

```ts
import { useTemplateRef } from 'vue';

import { useTableActions } from '#/hooks/use-table-actions';

const actionContainer = useTemplateRef<HTMLElement>('actionContainer');
const { actionWidth, maxVisible } = useTableActions(actionContainer, 'compact');
```

将 `ref="actionContainer"` 标在包住表格的元素上。在计算列配置时读取 `actionWidth.value` 作为操作列的 `width`。列配置改变后调用 `grid.setGridOptions({ columns: value })`。模板将 `:max-visible="maxVisible"` 传给行操作组件。只更新列宽会挤压按钮，只更新按钮数量会留下空白。

### 选择布局

第二个参数可以传布局名，也可以传入根据权限计算布局的函数。表中列宽单位为像素，两个数分别表示默认语言布局和英文 `en-US` 布局。

| 布局 | 使用场景 | 宽容器列宽 | 中等容器列宽 |
| --- | --- | --- | --- |
| `standard`（默认） | 角色等多操作列表 | 370 / 428 | 236 / 280 |
| `user` | 有账号管理资格的用户列表 | 236 / 280 | 236 / 280 |
| `compact` | 权限身份抽屉、字典明细 | 204 / 226 | 204 / 226 |
| `file` | 文件预览、下载和删除 | 222 / 288 | 236 / 280 |
| `view` | 只有查看入口 | 96 | 96 |

1. `view` 始终返回 96 像素，`maxVisible` 为 `undefined`。页面自行限定可用操作。操作日志和登录日志直接声明 96 像素的查看列。
2. 其余布局在移动端，或容器宽度大于 0 且小于 560 像素时，全部收入「更多」。此时列宽为 80 / 98 像素。
3. 中等容器从 560 像素起，默认小于 960 像素，英文小于 1060 像素。`standard` 和 `file` 留两个行内位置，`compact` 仍使用组件默认上限。
4. `user` 在中等和宽容器均保留两个行内位置。其余布局达到宽容器阈值后，`maxVisible` 为 `undefined`，使用组件默认上限。非移动端尚未测到有效宽度时也使用宽容器布局。

[用户列表](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/views/rights/sys-user/index.vue)按登录身份选布局。有全局账号管理资格时使用 `user`，其余人员有权限身份列表权限时使用 `compact`，否则使用 `view`。布局只分配空间，各项操作仍按[账号管理范围](../../admin/rights/sys-user.md#管理范围)与操作权限判断。

## 空值显示

列表、详情和弹窗中的空值（`null`、`undefined`、空字符串）留白。多行信息只显示有值的行，组合字段只在有值的内容之间添加分隔符。保留 `0`、`false`、数据中的横杠以及“尚未登录”等业务提示。表单输入提示不受影响。

完整开发示例见[开发第一个管理功能](../../framework/getting-started/feature.md)。
