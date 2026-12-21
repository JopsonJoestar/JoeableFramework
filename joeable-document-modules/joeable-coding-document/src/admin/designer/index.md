# 报表设计器接入

## 首次接入

ECWMS Website 装配通用 Admin 模块。设计器使用应用已有的 MySQL、Redis 与 XFile 存储。应用启动时只注册内置包，模板由管理员决定何时导入和更新。

1. Admin 全量建表脚本 `joeable-admin-schema.sql` 已包含报表设计器的 6 张表。本地开发使用空库时，按[首装顺序](../../ecwms/deployment/docker.md#首个管理员)建表并执行 `joeable-admin-init-data.sql`。已有库先[核对结构](../../ecwms/deployment/docker.md#base-data)，不要重复初始化。
2. 部署匹配的前后端。前端在 `joeable-frontend-modules/joeable-admin-monorepo` 执行锁文件安装。工作区补丁对应 `x-data-spreadsheet@1.1.9`，升级版本前需重新验证合并、粘贴、焦点、快捷键和撤销。
3. 登录超管运维，同步内置字典，确认 `REPORT_DATA_TYPE` 的 8 种类型可用。在 Web 资源树导入 `packages/business/designer/src/resources/designer.json`、`apps/ecwms/src/resources/locin.json`。已有菜单先检查冲突提示。按角色分配资源后重新登录。
4. 进入设计中心的报表中心，从标准模板导入入库订单，核对预检结果，确认后手动启用。启用前可以试排。已有同编码模板时，先导出备份，再按提示更新现有模板，系统检查目标 ID 和版本。
5. 从已审核订单打开打印预览，确认条码、明细和分单位小计。报表中心单独验证 PDF 导出。静默打印另见[Windows 打印插件](./print-plugin)。

## 业务与权限边界

| 对象 | 约定 |
| --- | --- |
| 模板 | `sys_report` 与 `sys_report_sheet`、`sys_report_dataset`、`sys_report_dataset_field`、`sys_report_dataset_param`、`sys_report_link` 同事务写入。有效编码以 `(report_code, deleted)` 联合唯一键约束，逻辑删除沿用框架规则。 |
| 版本 | `schemaVersion` 表示设计格式。主表 `version` 保护整个模板聚合，保存、启停和删除均需携带读取时的版本。冲突时重新读取或另存。 |
| 共享 | 所有组织共用模板、静态 JSON、缩略图和图片。图片经解码、大小和尺寸检查，统一存储在 XFile 的 `reports/` 路径。有效引用阻止文件删除。不要在模板中存放私人数据或凭证。 |
| 管理动作 | `Admin:Designer:SysReport` 下的 `Page`、`Create`、`Design`、`Enabled`、`DeleteById`、`Preview`、`ExportPdf`、`Print` 分开授权。导出模板包需设计和导出，另存需设计和新建。 |
| 业务动作 | 入库订单同时校验 `Ecwms:Locin:Order:GetById` 与 `Ecwms:Locin:Order:Print`，沿用订单详情的可见范围、逻辑删除和状态。仅开放预览与打印。 |

保存时，`SysReportFacade` 在同一事务内校验主版本并更新模板。工作表、数据集、字段、参数和关联分别由各表的 `saveSnapshot` 调用 `SysReportDetailSynchronizer`，只比较当前父级的明细。已有记录沿用数据库版本，新增前排除其他报表已经占用的主键，缺失明细按当前范围移除。空快照会清空该范围的明细。归属或版本冲突使整次保存回滚。运行和打印结果另由 `ReportSnapshotStore` 管理。

接口前缀为 `/designer/sys-report`。分页入口为 `GET page`，设计读写为 `GET get-by-id`、`POST save`。管理端以 `POST run` 携带模板 ID、版本和分数据集参数。业务页面以 `POST run-by-code` 提交固定编码和单据 ID。

```json
{
  "reportCode": "ECWMS_LOCIN_ORDER",
  "parameters": { "locinOrderId": "<入库订单主键>" }
}
```

返回 `runId` 和剩余秒数。打开登录保护的 `/designer/report-preview?runId=…`，通过 `GET run-result` 读取。保留路由名为 `ReportPreview`，禁止注册为动态菜单。后台将结果写到 Redis 的 `joeable:admin:designer:run:` 前缀下，固定十分钟。用户、权限身份或组织变化时拒绝读取。读取、图片、打印和导出按当前权限检查，单据入口额外重验原订单。参数调整或数据变化后需重新运行才产生新结果。

`POST preview-draft` 不生成正式运行标识。`POST export-pdf`、`print` 和 `prepare-print` 使用同一个快照及其分页布局，服务端复核范围、页尺寸和元素。模板停用、删除或快照过期后重新输出会失败。

## V2.5 工作台

改动位于 `packages/business/designer/src/views/designer/sys-report`。已有报表中心升级到 V2.5 只需更新 ECWMS 前端资源和承载资源的 Website。沿用现有模板格式、权限、接口和打印协议，无需再次执行建表脚本。

- `editor.vue` 维护当前工作表、选区和数据集。顶部工具与左面板共享数据集 ID，只有一个数据集时自动选中。工具栏按容器实测宽度收纳命令。左右面板同时显示会挤占 760 px 画布时，优先保留最近打开的面板。
- `use-object-selection.ts` 按对象类别和稳定 ID 解析当前目标。对象清单从当前工作表、图层顺序、字段和关联派生，主子关联按模板管理。页面设置和打印诊断的显示状态独立于选区。图表占位只读取元数据。
- `use-object-creation.ts` 在确认前持有独立草稿。切换、保存及预览共用离开检查。校验通过后由 `engine/object-commands.ts` 插入对象并提交一次历史。空单元格上的交互只在确认后创建来源单元格。图片上传返回时核对模板、工作表、目标图层及草稿身份，取消或替换后忽略迟到的结果。
- 新的位移和尺寸按 0.01 mm 提交。锚点采用单个 Excel 地址。属性回填要保留未编辑数值的原始精度和已有链接的参数映射。图层修改后刷新网格参考线和诊断，手动范围的越界 ID 全量记录，面板只列前四条位置提示。
- 组件的深色样式使用 `html.dark .组件内类名` 配合 `scoped`。Vue 编译 `:global(.dark) .warn` 时会丢失后面的局部选择器。修改样式后运行 `theme-isolation.test.ts`，检查生产包并往返工作台和报表中心，比较侧栏文字与图标颜色。

## 从业务页面打开预览

[入库订单打印入口](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/apps/ecwms/src/views/locin/order/use-locin-order-print.ts) 先核对单据类型、状态和两项权限，再调用 `useReportPreview()` 返回的 `previewReport('ECWMS_LOCIN_ORDER', { locinOrderId })`。公共包处理防重复提交、浏览器拦截、打开独立预览和失败时关闭空窗口。报表中心、编辑器及运行页按需加载。单据取数和输出动作仍由业务提供器校验。

## 增加业务数据源

参考 Website 的 `config/LocinOrderReportProvider.java` 和 `src/main/resources/designer/templates/ECWMS_LOCIN_ORDER.zip`。

1. 在接入应用注册 `ReportDataProvider` Bean。声明唯一的 `code()`、显示名称、基础权限、字段和参数。数据集字段使用稳定编码，主键使用字符串，数量使用 BigDecimal。保留金额、小数和大整数精度。
2. 在 `query` 中通过业务 Facade 取数，使用当前登录身份和既有可见范围。返回对象或对象列表，单个数据集最多 10,000 行和 20 MiB，限时 15 秒。不要信任客户端传入的用户或组织。入库订单复用详情行与 LocinTotalsCalculator，按单位编码分组，展示单位名称，找不到名称时保留编码。
3. 通过 `checkSnapshotAccess` 重验原始记录的权限、状态与范围。业务直达还需实现 `businessActions`，返回该次运行允许的动作。未声明业务动作的提供器不能直接授权单据运行。
4. 在报表中心设计模板并导出 ZIP。业务直达模板只使用登记的单个数据提供器，保留其必填参数原名。将包放入 Website 类路径 `designer/templates/`，以 `ReportBuiltinTemplate` 注册编码、名称、文件名与提供器编码。
5. 验证两种入口、失效权限和组织切换。检查多单位、长商品名、跨页、无数据和大数值。入库订单的单元测试覆盖实际内置包解码、条码和分单位展开。

## 外部数据和模板交换

默认可用本地 Java 提供器、登录用户和静态 JSON。外部 HTTP 数据源的允许列表默认为空。仅在服务端声明目标地址及凭证引用，以下配置示例需换成实际批准的业务接口。

```yaml
joeable:
  designer:
    external-api:
      allowed-base-urls:
        - https://reports.example.test/api/
      credentials:
        partner:
          description: 合作方报表
          base-url: https://reports.example.test/api/
          type: BEARER
          value: ${REPORT_PARTNER_TOKEN}
```

也可配置 `API_KEY` 并指定 `header`。模板只选择引用名，目标需同时符合允许列表和凭证的地址范围。连接超时 3 秒，请求超时 15 秒，不跟随重定向。响应限制 20 MiB。预检通过后仍应测试取数。

ZIP 使用版本 1 清单，含 `manifest.json`、`definition.json` 及按需携带的 `assets/<id>.png`。压缩包上限 30 MiB，解压累计上限 100 MiB。导入验证散列、图片、内部标识、外部提供器和钻取依赖，重新分配标识并保存为停用模板。缩略图不随包交换。依赖旧 Feign、场站提供器、缺失模板或未安装字体时应先处理提示。不要直接修改 ZIP 中的 JSON，内容变化会导致清单校验失败。

默认字体为 Noto Sans SC。附带西文字体及许可见 Admin 资源目录 `designer/fonts`。外置字体目录由 `joeable.designer.font-directory` 指定。需要自行确认允许浏览器分发及 PDF 嵌入的授权，再放入 `msyh.ttc`、`msyhbd.ttc`、`simsun.ttc`、`simhei.ttf` 或 `simkai.ttf`。容器中请配置容器内只读挂载路径。
