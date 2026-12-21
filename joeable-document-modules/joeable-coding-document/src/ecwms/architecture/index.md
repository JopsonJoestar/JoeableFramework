# 应用架构与模块装配

ECWMS 的 Web 端由 [Website](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-website-modules/joeable-ecwms-website/pom.xml) 和前端工作区中的 `apps/ecwms` 组成。Website 同时引入 [Admin](../../admin/architecture/index.md) 和 `joeable-logical-ecwms`，在一个进程中提供管理接口和打包后的页面。

## 请求从哪里进入

![开发时浏览器经 Vite 代理访问 Website，部署后页面和接口同源。Admin 使用数据库、Redis 和私有文件存储。](./website.svg)

| 场景 | 页面和接口 | 参考 |
| --- | --- | --- |
| 开发页面 | Vite 提供页面，`/api` 代理请求转发到本机 Website | [前端开发](../development/index.md) |
| 测试交付包 | Maven 在打包阶段构建前端，应用从 JAR 提供静态资源和业务接口 | [打包与运行](../deployment/index.md) |
| 本机部署 | Docker Compose 编排 Website、MySQL 和 Redis | [Docker 部署](../deployment/docker.md) |

Vite 默认将 `/api` 转发到本机 Website，移除该前缀。部署后，Website 同时响应页面和业务请求。

## 应用边界

| 位置 | 职责 |
| --- | --- |
| Starter | 提供 HTTP 响应、认证主体、数据访问、日志采集和文件存储等通用能力 |
| Admin | 处理[登录与多身份](../../admin/system/sys-login.md)、权限、基础资料和日志查询 |
| ECWMS 后端 | 维护 51 个业务枚举。`modules.cost` 根据有效作业和不可变库存流水[核算费用](../development/cost.md)。`modules.locout` 负责[出库](../development/outbound.md)，与入库、库内作业共用库存服务。在 `modules.basedata` 提供基础资料，在 `modules.rule` 提供[作业规则与试算](../development/index.md#operation-rules) |
| Website | 选择运行配置，装配数据范围提供者、用户展示缓存和静态资源访问策略 |
| ECWMS 前端 | 获取[登录上下文](../../admin/system/sys-login.md#登录上下文)，生成菜单，处理授权变化与会话失效 |

## 业务入口与表级读写

ECWMS 按可独立执行的业务提供 Facade。以入库为例，`LocinOrderFacade` 负责入库订单，`LocinJobFacade` 负责作业单，`LocinJobActFacade` 负责收货，`LocinJobPlanFacade` 负责上架计划，`LocinJobPutFacade` 负责实际上架。计划只预留容量，实际上架才变更库存。每个入口自行校验权限范围、状态和版本，组织完整事务。

- 业务协作类归本业务的 `facade.support`。入库作业在 `LocinCatalog` 检查供应商、承运人和班组。入库、出库、盘点及计费从基础资料的 `PartnerCatalog` 和 `SkuCatalog` 获取合作关系、商品和包装快照。
- 每张业务表对应自己的 Mapper、Service 接口及实现。单据明细由所属表的 Service 按主键范围查询和写入，仓库行锁由 `WarehouseService.getByIdForUpdate` 获取。出库分配由 `LocoutTaskAllocator` 逐条提交，计费由 `CostBillGenerator` 按合同提交。
- 库存来源、库存事件、库存事件明细、计费费率快照和日租明细沿用 `BaseService`。五个表级接口通过 `AppendOnlyOperations` 只开放新增、查询及各表专有的只读操作。上架、拣货、波次规则通过 `RuleHeaderOperations` 和 `RuleItemOperations` 复用主表与明细操作，分别由六个表级 Service 实现。

## 入库与库存

[Android 手持端](../mobile/index.md)与 Web 连接同一 Website。Web 维护订单和作业，手持端提供扫码输入。两类入口分别校验权限，复用 `modules.locin` 的任务、计量、收货和上架服务。计划调用作业规则推荐，实际位置由服务端校验现场扫描结果。

`modules.stock` 在同一数据库事务内写入来源、余额和变动记录，提供只读查询。接口和冲销约束见[入库与库存](../development/inbound.md)。

入库、出库分别通过 `LocinJobAttachmentBinding` 和 `LocoutJobAttachmentBinding` 管理作业归属、附件分类与文件快照。两者使用同一个 `AttachmentFileAccess`，由 Website 的 `AdminFileAccessAdapter` 校验上传人、锁定文件和下载。下载前先验证附件属于当前作业。Website 的 `LocinJobAttachmentReference` 只检查入库作业对文件的引用。

## 库内作业与综合查询

`modules.locner` 维护移仓、盘点和冻结。移仓与上架共享目标容量计算，盘点差异、移仓占用与人工冻解经同一库存服务写入。Web 的综合查询继续使用 `/stock/item`。手持端 `/pda/common` 和 `/pda/query` 使用独立的仓库选择与扫码权限。见[库内作业与库存占用](../development/internal.md)。

## 仓储数据库设计

`joeable-logical-ecwms` 通过 `joeable-starter-mybatis-plus` 使用 Core 枚举契约。它与 Admin 分别由 Website 引入，两个业务模块互不依赖。启动时由 Admin [扫描内置字典](../../admin/basedata/sys-dict.md#枚举同步)，管理员手动同步后即可维护名称、颜色和排序。

[V1.4 表目录](../database/index.md)按基础资料、仓储作业和费用列出设计中的业务表。结合[实体关系图](../database/relationship.md)查看收货、库存、装车和结算的关联，按[业务枚举](../database/enums.md)核对编码。同步字典只写入 Admin 字典表。[开仓资料接口](../development/index.md#base-data)对应前 18 张表。`EcwmsAutoConfiguration` 扫描 ECWMS 业务组件和 MyBatis Mapper，Website 的 `EcwmsDirectory` 使用 Admin 的组织和用户查询实现 `BusinessDirectory`。组织编码由服务端从当前允许的组织解析，审计姓名按当页人员 ID 集合统一读取。

## 调试顺序

先确认 [Website 配置](../configuration/index.md)指向预期的数据库和 Redis，再核对[首个管理员](../deployment/docker.md#首个管理员)。能登录但没有业务菜单时，检查[初始配置](../development/index.md#初始配置)。能看到菜单却打不开页面时，核对[组件路径和权限](../development/resources.md)。
