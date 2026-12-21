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

使用超级管理员身份在「超管运维」先同步[系统字典](../../admin/basedata/sys-dict.md#枚举同步)，再分别导入[网页后台和手持终端资源](./resources.md)。首次导入后，为普通角色授予要访问的菜单和操作。

| 配置 | 页面与操作 |
| --- | --- |
| [权限管理](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/resources/rights.json) | 组织、角色、用户及账号管理资格。身份维护和角色授权分别使用抽屉。 |
| [基础资料](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/application.ts) | [开仓资料](#base-data)的九个同级入口和[文件管理](../../admin/basedata/sys-file.md)。字典管理仍从超管入口访问。 |
| [作业规则](#operation-rules) | `src/resources/rule.json` 提供上架、拣货、波次三类规则，各自授予查看、目录、创建、修改、启停、删除和试算权限。 |
| [入库和库存](./inbound.md) | 网页后台分别导入 `locin.json`、`stock.json`。收货和上架在入库作业内执行。库存菜单只提供查询。 |
| 库内作业、出库管理 | 分别导入 `locner.json` 和 `locout.json`，按岗位授予执行和确认操作。 |
| 费用管理 | 导入 `cost.json`，分别核对费率、合同、仓租、核算及对账。 |
| 经营分析 | 导入 `analysis.json`，核对作业、库存、库位和费用分析。 |
| [设计中心](../../admin/designer/index.md) | 导入 `designer.json`，核对报表中心与入库订单模板。 |
| [Android 手持端](../mobile/index.md) | 切换手持终端资源树，导入 `pda.json`，按岗位授予仓库、作业、扫描、确认和记录权限。 |
| [日志管理](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/resources/logging.json) | [操作日志](../../admin/logging/sys-log.md)和[登录日志](../../admin/logging/sys-login-log.md)分别设置菜单与详情权限。 |

组织、角色和用户页面通过 [`useSysRights()`](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/src/hooks/use-sys-rights.ts) 读取当前登录身份、判断管理员角色和检查操作权限。后端负责接口鉴权。只有角色编码精确等于 `001` 时显示超管入口。

## 开仓资料接口 {#base-data}

[基础资料字典](../database/basedata.md)给出 18 张表的字段及索引。按 `/basedata/{对象}/{动作}` 调用，前端通过 `requestClient` 访问。GET 查询使用 `page`、`pageSize` 分页，`get-by-id` 接收对象主键。POST 写入使用 JSON，`create` 和 `update-by-id` 返回主键，修改和启停携带 `version`，`enabled` 传目标布尔值。代码、条码和三位海关代码使用字符串。每次成功写入后重新读取记录版本。

| 对象 | 写入范围及专用动作 |
| --- | --- |
| `unit`、`country`、`currency` | 只能建档、编辑和启停。单位换算 POST `unit/convert` 接收 `sourceCode`、`targetCode`、`quantity`，返回按目标单位精度四舍五入的十进制文本 |
| `customer`、`vehicle` | 客户的 `contacts`、`banks`、`relations` 随主表事务保存，也可调用 `contact`、`bank`、`relation`。删除按明确提交的子表 ID 执行。完整账号与证件号使用独立权限 |
| `warehouse`、`ware-zone`、`ware-bin` | 一个仓库可关联多个委托人。仓库列表行进入指定仓库的库区库位视图，库区和库位操作均在仓库管理下按按钮授权。库区分页支持 `keyword` 匹配同仓编码或名称。库位 `batch-create` 与 `batch-update` 每次接收同仓 1 至 1000 行，修改行提供 ID 和版本，统一变更值放在请求顶层。变更启用状态同时校验批量修改和启停权限 |
| `pack`、`sku` | `pack/convert` 试算各层数量。商品提交 `packs`、`barcodes`、`skuExtJson`。GET `sku/get-by-barcode` 按委托人和条码确定包装与层级 |
| `ext-field-config` | GET `list` 按委托人及业务作用域读取配置，商品表单与筛选仅使用已授权的有效配置 |

### 导入内置资料 {#builtin}

`joeable-logical-ecwms/src/main/resources/basedata/` 下的 `unit.json`、`country.json`、`currency.json` 随应用打包。每份文件记录版本、核对日期、资料明细和常用标记，运行时离线读取。更新时核对[海关单位](https://www.singlewindow.cn/#/parameterDetail?pqcode=CusUnit&flags=1)、[国别地区](https://www.singlewindow.cn/#/parameterDetail?pqcode=CusCountry&flags=1)、[国别映射](https://www.singlewindow.cn/#/parameterDetail?pqcode=CusMappingCountryCode&flags=1)和[币制映射](https://www.singlewindow.cn/#/parameterDetail?pqcode=CusMappingCurrencyCode&flags=1)，连同版本和测试用例更新后重新打包。

海关代码按三位字符串保存，国别和币别使用原关代码。国别按[联合国 M49](https://unstats.un.org/unsd/methodology/m49/overview/)交叉核对 ISO 字段，特殊条目缺少可靠映射时留空。币别 ISO 数字码和金额精度以 [SIX 维护的 ISO 4217](https://www.six-group.com/en/products-services/financial-information/market-reference-data/data-standards.html) 为准。海关提供单位代码和中文名称，英文名、符号、类型、精度、换算和常用标记为应用配置。

| 接口 | 行为 |
|---|---|
| `GET /basedata/{对象}/import-preview` | 对象取 `unit`、`country`、`currency`，需要 `ImportPreview`。返回版本、核对日期、`previewVersion` 和 `items`。每行包含代码、常用标记、标准值、当前值、差异字段和引用限制 |
| `POST /basedata/{对象}/import` | 需要 `Import`，提交 `codes`、`previewVersion`、`overwrite`。覆盖另查 `UpdateById`。返回 `created`、`updated`、`skipped`、`restricted` 四组代码 |

`StandardDataImporter` 使用 Core 的 [ImportStatusEnum](../../framework/backend/core/json.md#业务枚举) 逐条判定，按 `CREATE`、`UPDATE`、`SKIP`、`RESTRICTED` 分别汇入上述四组。页面按 `IMPORT_STATUS` 字典展示结果。预览时区分「已存在」和「数据差异」，前者表示值相同，后者表示有差异且未选择覆盖，两者均计入跳过。

同类导入在一个事务中完成。重新锁定比对数据并计算版本，过期返回 `4103`。按代码解析基准单位，先写缺失的基准，随后写从属单位。单位的名称、类型、符号或换算关系发生变化且已有引用时，导入将该行列为受限。内置资料未提供的单位符号和 ISO 字段保持原值。基准单位必须启用，名称和类型与目录一致，且无上级基准、换算系数为 1。对不兼容的基准，先单独核准，再重新预览从属单位。可执行项中任一写入失败则回滚。记录操作日志。相同资料不重复写入，常用标记只影响前端默认选择。

### 选择器与数据范围

`components/basedata` 提供十种业务选择器及组织选择器。各业务对象的 `options` 由对应 Controller、Facade、表级 Service 和 Mapper 提供。选择器分别授权 `Ecwms:BaseData:对象:Options`，组织选项挂在客户管理下，库区和库位选项挂在仓库管理下。容量试算使用 `Ecwms:BaseData:WareBin:Capacity`。GET `options` 按 `keyword` 服务端搜索，滚动分页。以 `value` 精确回显停用或不在当前页的记录。单位默认提交业务代码，选择换算基准时传 `byId=true` 和 `baseOnly=true`。客户可用 `customerType`、`sysOrgId`、`entrusterId` 过滤，商品按委托人或条码检索，库区库位按仓库联动，包装按 `mainUnit` 过滤。

组织资料的常规查询经 `@DataScope(selfWithinOrg = true)` 约束。单行操作按当前身份校验创建人、所属组织及额外组织。仓库服务视图要求传入有权访问的 `warehouseId`，商品还需传入 `entrusterId`。服务关系有效时只返回选项所需信息，不能据此读取跨组织的客户详情或编辑商品。启停关系后重新查询。权限码前缀为 `Ecwms:BaseData`，对应对象和操作名使用大驼峰。

### 部署与验收

仅在已授权的目标环境按[部署步骤](../deployment/docker.md#base-data)准备基础资料表。用两个组织和一组隔离样本检查同仓编码唯一、跨委托人条码复用和停用关系的可见性。对同一记录用旧版本再次提交，核对 API 失败、数据库内容及操作日志。批量修改须分别覆盖未传字段、显式零和显式停用。

## 账号和权限身份

「账号管理」是独立的管理资格。通过内置权限管理资源登记后，按[用户管理](../../admin/rights/sys-user.md#管理范围)检查登录组织、资格和对应按钮权限。

用户分页仅按用户代码、用户名称和状态筛选。部门管理员查看基本资料，身份抽屉根据 `canCreate`、`manageable`、`readOnlyReason` 及对应按钮权限显示动作。跨范围身份隐藏，本角色或含越界授权的身份只读。仅有其他部门身份时仍可新增本部门下级身份。角色资源授权会影响所有使用该角色的组织。

## 前端业务目录

以应用或公共业务包的 `src/` 为根，根据接口路径的模块和对象查找业务文件。目录和文件名使用小写短横线。保留 `locin`、`locout`、`locner` 等业务缩写。入库订单与出库订单分别使用 `locin-order` 和 `locout-order` 区分，商品和系统用户沿用 `sku` 和 `sys-user`。

| 职责 | 位置 | 示例 |
| --- | --- | --- |
| 请求与契约 | `api/<模块>/<对象>/index.ts` 定义请求，`model.ts` 定义参数和结果 | `/locout/job-pick/reallocate` 归 `api/locout/job-pick/` |
| 页面入口 | `views/<模块>/<对象>/index.vue` 组织查询、权限和交互 | 出库作业页 `views/locout/job/index.vue` 组合任务和拣货 |
| 内部组件 | 所属对象的 `components/<业务名>[-用途]-<角色>.vue` | `locout-job-pick-reallocate-modal.vue`、`sku-editor.vue` |
| 页面逻辑 | `<业务名>-<职责>.ts` 或 `use-<业务名>-<职责>.ts` | `cost-rate-fields.ts`、`use-locin-order-print.ts` |
| 配套测试 | 同名文件加 `.test.ts`，跨页测试放在包的 `tests/` | `locout-load-selection.test.ts` |

一个页面可以组合多个对象。拣货表格放在 `views/locout/job-pick/components/`，随作业页打开。订单与作业共用的编辑器放在该模块的 `shared/document/components/`。跨模块共用的商品属性表单放在应用的 `src/components/basedata/`。应用内通用组合式函数和纯计算分别放在 `src/hooks/` 和 `src/utils/`。

多个对象使用相同请求契约时，可以在 `api/<模块>/shared/<主题>/` 复用请求实现，例如国家、币种与单位共用 `basedata/shared/standard-data/`。只有对象自己的接口才由该对象维护。跨包调用遵守[公共业务包接入](../../framework/frontend/architecture/integration.md)的公开导出约定。

[权限页面](https://github.com/JopsonJoestar/JoeableFramework/tree/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/rights)与[权限接口](https://github.com/JopsonJoestar/JoeableFramework/tree/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/api/rights)按业务对象分目录。对象目录下的组件和工具按职责命名，例如 `components/sys-res-editor.vue`、`components/sys-res-import-modal.vue` 和 `sys-res-tree.ts`。组织、资源、角色、用户的菜单入口保留为各自的 `index.vue`。用户管理打开[权限身份抽屉](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/rights/sys-rights/components/sys-rights-drawer.vue)，角色管理打开[角色授权抽屉](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/rights/sys-role-auth/components/sys-role-auth-drawer.vue)。这两个抽屉没有独立的菜单入口。

权限管理和基础资料的接口方法使用动词和业务对象命名，例如 `getSysUserPage`、`saveSysRoleAuth` 和 `listSysDictItems`。资源树筛选和授权范围计算分别由[资源树工具](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/rights/sys-res/sys-res-tree.ts)和[角色授权工具](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/rights/sys-role-auth/sys-role-auth-grant-tree.ts)处理。组织和角色共用 [`buildTreeNodes()`](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/src/utils/tree-util.ts) 构建树节点。

## 接入业务页面

以用户管理为例，在 `packages/business/admin/` 下先确认 `src/api/rights/sys-user/` 的入参和响应类型，再在 `src/views/rights/sys-user/index.vue` 消费分页结果。新增功能时按以下顺序检查。

1. 在[接口请求](./requests.md)中处理返回值、字段错误和权限变化。
2. 注册[页面组件与菜单](./resources.md)，确认授权后能从导航进入。
3. 补齐[中英文文案](./locales.md)，使用普通角色检查页面、按钮和异常反馈。

## 保护编辑输入

使用 Vben 表单的业务抽屉或弹窗可复用 `@joeable/core/hooks/use-editor-guard`。将 `useEditorGuard(form)` 返回的 `onBeforeClose` 交给弹窗，确认时调用 `submit`。保存函数只负责本次写入，成功回调负责通知列表刷新。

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

两类日志抽屉通过 `views/logging/shared/detail/use-log-detail.ts` 的 `useLogDetail` 加载详情、重试读取和复制链路 ID。展示字段和事件含义由各抽屉维护。

## 上传文件

从 Admin 文件接口导入上传函数。每次选择一个文件，得到文件 ID 后随业务表单提交。

```ts
import { uploadSysFile } from '@joeable/admin/files';

const result = await uploadSysFile(file);
form.fileId = result.sysFileId;
```

第二个参数可传 `{ signal: controller.signal, onProgress }`。进度表示已发送的请求比例，达到 100% 后仍需等待成功响应。用户取消或组件卸载时调用 `controller.abort()`，取消请求不会撤销服务端已完成的上传。

[文件管理](../../admin/basedata/sys-file.md#文件接口)的缩略图、预览和下载分别通过带登录身份的客户端取流。业务表单只保存文件 ID。富文本需要持久化图片访问方式时由业务配置 `imageUpload`，正文中不保存临时 Blob 地址或访问凭据。

## 行操作布局

表格的可用空间会随侧栏、抽屉和分栏变化。[useTableActions](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/core/src/hooks/use-table-actions.ts) 测量表格的外层容器，返回操作列宽度 `actionWidth` 和行内操作上限 `maxVisible`。在[表格的操作插槽](../../framework/frontend/components/vxe-table.md#表格行操作)中使用 [JoeTableAction](../../framework/frontend/components/joeable.md#joetableaction)。

```ts
import { useTemplateRef } from 'vue';

import { useTableActions } from '@joeable/core/hooks/use-table-actions';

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

[用户列表](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/business/admin/src/views/rights/sys-user/index.vue)按登录身份选布局。有全局账号管理资格时使用 `user`，其余人员有权限身份列表权限时使用 `compact`，否则使用 `view`。布局只分配空间，各项操作仍按[账号管理范围](../../admin/rights/sys-user.md#管理范围)与操作权限判断。

## 空值显示

列表、详情和弹窗中的空值（`null`、`undefined`、空字符串）留白。多行信息只显示有值的行，组合字段只在有值的内容之间添加分隔符。保留 `0`、`false`、数据中的横杠以及“尚未登录”等业务提示。表单输入提示不受影响。

完整开发示例见[开发第一个管理功能](../../framework/getting-started/feature.md)。

## 作业规则接口 {#operation-rules}

`com.joeableframework.ecwms.modules.rule` 为上架、拣货、波次提供三个入口。路径分别为 `/rule/put-rule`、`/rule/pick-rule`、`/rule/wave-rule`，权限前缀分别为 `Ecwms:Rule:PutRule:`、`Ecwms:Rule:PickRule:`、`Ecwms:Rule:WaveRule:`。先在[本地部署](../deployment/docker.md)中核对六张表和内置资源。

| 方法及相对路径 | 权限末段 | 契约 |
| --- | --- | --- |
| GET `/page` | Page | `page`、`pageSize`，按仓库、委托人、名称、状态过滤，按优先级、名称、主键稳定分页 |
| GET `/get-by-id` | GetById | `ruleId` 返回主表及有序步骤 |
| GET `/catalog` | Catalog | 返回允许的项目、阶段、说明、控件、初始值、选项和互斥项目 |
| POST `/create` | Create | 传完整配置，返回主键。初始停用 |
| POST `/update-by-id` | UpdateById | `ruleId`、`version`、`config`，完整替换配置，仓库不可改 |
| POST `/enabled` | Enabled | `ruleId`、`version`、`enabled`，启用前复核全部有效步骤 |
| POST `/delete-by-id` | DeleteById | `ruleId`、`version`，须先停用 |
| POST `/simulate` | Simulate | 传模拟业务数据，`draft` 可指定完整配置。省略时匹配已启用规则 |

### 配置与并发

主表使用 `warehouseId`、`ruleName`、`rulePriority`、可选 `entrusterId`、`remark`。上架和拣货可指定 `skuId`，波次可指定 `carrierId`、`maxOrderCount`、`cronExpression`。未限定的维度留空。复制只取配置，不传主键、启用状态、审计字段和版本。下面是一条只在指定库区优先上架的草稿，替换示例中的两处主键即可提交。

```json
{
  "ruleName": "存储区优先",
  "warehouseId": "warehouse-id",
  "rulePriority": 100,
  "items": [
    {"ruleCode":"ZONE","ruleOrder":10,"enabled":true,"ruleParams":{"mode":"PREFER","wareZoneIds":["zone-id"]}},
    {"ruleCode":"SEQUENCE","ruleOrder":20,"enabled":true,"ruleParams":{"direction":"ASCENDING"}}
  ]
}
```

按[字段字典](../database/rule.md)写主表和明细。目录分别有 13、12、9 项，共用 29 个[项目编码](../database/enums.md#rule-code)。同一套配置的顺序与项目均不可重复。停用步骤仍需符合参数结构。运行时至少启用一项。字段控件取自目录，提交值白名单与目录一致。禁止未知键、重复选项和可执行脚本。

| 项目 | 参数 |
| --- | --- |
| ZONE | `mode` 取 ONLY 或 PREFER，`wareZoneIds` 为当前仓库的库区主键集合 |
| FUNCTION、MODE、BIN、MIXING | 分别为 `functions`、`modes`、`bins`、`attributes` 非空集合 |
| CAPACITY | `dimension` 取 QUANTITY、AREA、VOLUME、GROSS 或 PALLET，另传 `direction` |
| RECEIPT、拣货 PRODUCTION、SEQUENCE、CREATED、SENDING、DELIVERY | `direction` 取 ASCENDING 或 DESCENDING |
| EXACT、EXPIRY | 步骤上的 `measureDimension`、`missingExpiryPolicy` 独立存储，对应的 `ruleParams` 均为空对象 |
| WINDOW | `start` 和 `end` 采用当地 HH:mm，左闭右开，允许跨日 |
| PLATFORM、TYPE、EXPRESS | `values` 为空数组时不筛选，`group` 控制附加分组，两者至少启用一项 |
| 其他项目 | `ruleParams` 为空对象 |

主表沿用仓库组织。查询按数据范围限制，写入及试算重新校验仓库、服务关系、商品、承运商和库区。启用和完整修改在读已提交事务内锁定同一仓库行，再检查同类已启用规则。两个范围的每个维度都相等或至少一边不限时，范围相交。同优先级禁止相交。主表按版本更新，先逻辑删除旧明细再写入新序列。失败回滚主从更新，继续编辑前重新查询服务端版本。

### 试算数据与结果

- 上架和拣货必传 `warehouseId`、`entrusterId`、`skuId`、`shipperId`、`bonded`、`qcStatus`、`qty`。货主标识供模拟比对。上架 `occupancies` 按库位单位提供实物和计划占用，需求实测值使用商品单位。计量缺失时可使用商品折合值，不能核实的受限库位列出原因。
- 拣货 `stocks` 按来源行分别传在库、占用、冻结、实际整包装数量、来源倍率、收货时间、效期快照及存放状态。非主单位精确匹配使用可用部分的实测量，拆取后无剩余实测值时停止该维度的匹配。日期时间为 `yyyy-MM-dd HH:mm:ss`，日期为 `yyyy-MM-dd`。
- 波次 `orders` 逐单匹配。相同订单号不可重复。先过滤再分组，最后按单数切分。时间基于仓库时区，六段表达式从秒开始。指定波次配置与空订单数组可预览后续五次触发时间。
- 单次接收最多 3,000 条占用、1,000 条库存或 2,000 条订单。`steps` 按首次未通过条件计数，`candidates` 记录候选依据，`allocations` 或 `waves` 返回建议。波次结果中的 `customerNames` 仅包含通过权限及服务校验的委托人和承运商，供显示分组名称。`requested = assigned + remaining`。自动匹配的 `snapshots` 包含主键、版本、作用域和步骤，草稿没有持久化标识。计算器不访问数据库。
- 真实收货、库存分配与组波接入时，调用方负责事务内复核、库存变动及向 `w_locin_job_plan_item`、`w_locout_job_pick_item`、`w_locout_job_wave` 写入规则主键与 `rule_snapshot`。当前试算不写上述业务表，也不注册定时任务。
