# Docker 部署与运维

每个 Website 工程通过自己的 `_docker/` 目录管理本地环境。ECWMS 的开发与真实集成验收共用 Compose 项目 `joeable-ecwms-local`，由 Website 提供内嵌前端和业务接口。单独运行 JAR 的方式见[一体化打包与部署](./index.md)。

## 环境要求

使用 PowerShell 7.4+、JDK 21（设置 `JAVA_HOME`）、Maven、[工作区指定的 Node.js 和 pnpm](../../framework/frontend/architecture/index.md#本地开发)，以及支持 `up --wait` 的 Docker Compose。下文面向本机 Docker Desktop。直接运行 JAR 或配置正式环境见 [Website 运行说明](./index.md)。

## 服务组成

Website 工程按 `joeable-{应用}-website` 命名，本地 Compose 项目使用 `joeable-{应用}-local`，应用镜像使用 `joeable-{应用}-website:local`。ECWMS 的配置由 `joeable-ecwms-website` 维护，构建的应用镜像为 `joeable-ecwms-website:local`。

[compose.yml](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-website-modules/joeable-ecwms-website/_docker/compose.yml) 默认启动以下三个服务。Website 使用 [docker 配置](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-website-modules/joeable-ecwms-website/src/main/resources/application-docker.yml)，通过容器网络连接 `mysql:3306` 和 `redis:6379`。

| 服务 | 版本 | 宿主机入口 | 数据卷 |
| --- | --- | --- | --- |
| Website | 一体化 JAR，JRE 21 | ECWMS 首页 `http://localhost:18081/` | `website-logs`、`website-uploads` |
| MySQL | 8.4.9 | 仅容器网络 | `mysql-data` |
| Redis | 7.4.12-alpine | `127.0.0.1:16379` | `redis-data` |

访问 `http://localhost:18081/` 时，宿主机将请求转入 Website 容器的 `8080` 端口。数据库和 Redis 连接使用容器网络地址。

## 开仓资料表准备 {#base-data}

新数据卷按[首装顺序](#首个管理员)一次建齐系统表与仓储表。已有数据卷保持原状，启动前可以只读检查运行中的本机 MySQL。

~~~powershell
./joeable-website-modules/joeable-ecwms-website/_docker/start-local.ps1 -CheckOnly
~~~

脚本从 Admin 和 ECWMS 两份建表 SQL 读取预期结构，再从当前库读取元数据。逐表检查 InnoDB、列类型和可空性、可见索引的列序与唯一性、具名 CHECK 约束是否启用。它只核对所需对象，不校验额外对象、默认值、约束表达式等价性、权限数据或库存余额。检查失败时保留卷，停止本次 Website 更新。已运行的旧实例不会自动下线。

| 已核实的起点 | 执行范围 |
| --- | --- |
| 仅有 Admin | 核对原账号、组织、授权和文件引用。旧版缺少全部六张报表表时先评估 Admin 的 `joeable-admin-designer-upgrade.sql`，逐表对照本版。确认不存在业务同名表后，按授权单独安装 ECWMS 表。不要重放初始数据。 |
| 旧版 ECWMS | 核对版本、结构、存量样本与资源树。按下文分别评估仓库资源、库内作业、出库和费用升级。各段脚本不可按文件名直接串行重放。 |
| 已完整 | 只检查，无需重新建表或导入原账号。 |
| 来源不明、局部缺表或中断 | 停止写入并记录已执行的步骤。核对字段、索引、约束、存量单据与备份后，逐项决定补齐或恢复。 |

升级前确认停写并保留同一时点的数据库、上传文件、配置与应用版本，记录授权关联、库存及费用汇总。MySQL 的 DDL 可能单独提交，例程异常回滚不能撤销已生效的建表或加列。恢复时优先在独立空库重建并核对文件引用、登录、仓库查询、代表单据和汇总。切换后如已有新写入，先核清增量和补录范围，不能用旧副本直接覆盖。

更新 Website 后导入[网页与手持端资源](../development/resources.md)。按[手持端构建和安装](../mobile/index.md)部署测试包，执行一次 Web 下达、手持收货、上架和 Web 查账，再交换两端核对跨端可见性。

更新 Website 后，在网页后台单独导入「作业规则」，检查一个目录、三个菜单、二十一个按钮。重复导入应全部跳过。在系统字典同步新增的 `RULE_CODE` 及 29 项，重新加载登录上下文，按[接口约定](../development/index.md#operation-rules)验证维护、试算及授权。默认不会创建规则、调度任务、库存或订单。

已有独立库区库位菜单的环境先备份 `sys_res`、`sys_role_auth` 并暂停资源维护。在获授权的目标库使用支持 `DELIMITER` 的 MySQL 客户端执行 `joeable-logical-modules/joeable-logical-ecwms/_database/joeable-ecwms-v2.1-warehouse-resource.sql`。脚本需例程创建、执行和清理权限。先核对原 16 个操作以及相关角色是否已拥有仓库管理菜单。脚本将旧菜单转为操作，保留资源主键和原授权，数据校验失败时回滚。若执行器在异常后中止，重跑前先核实并清理本次脚本留下的同名过程。新环境直接导入资源即可。

更新 Website 后，在资源管理中导入「网页后台」的「基础资料」内置配置。重新加载登录上下文，检查 9 个业务入口与文件管理同级，重复导入新增数应为零。再按[开仓资料接口](../development/index.md#base-data)验证查询和写入。

## 构建与启动

首次使用或应用代码、前端资源、运行配置变化后，启动本机 Docker 引擎，在仓库根目录执行以下脚本。

```powershell
./joeable-website-modules/joeable-ecwms-website/_docker/start-local.ps1
```

[启动脚本](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-website-modules/joeable-ecwms-website/_docker/start-local.ps1)按以下顺序准备应用。

1. 检查本机 Docker 引擎和构建工具，读取 Compose 解析出的项目名及宿主机端口。本项目中同一服务已经发布的端口可以复用。其他进程占用所需端口时，脚本在打包前报错。
2. 执行 `mvn -B -pl :joeable-ecwms-website -am clean package`。在 `prepare-package` 阶段，Website 按锁文件安装前端依赖并强制执行生产构建。安装、构建或关键资源检查失败都会中断打包。[Dockerfile](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-website-modules/joeable-ecwms-website/_docker/Dockerfile) 从 Website 的 `target` 目录复制可执行 JAR。
3. 启动或复用 MySQL 和 Redis，等待两者健康，按[结构检查](#base-data)核对现有库。检查通过后再构建并启动 Website。Website 的健康检查会请求首页并确认页面包含应用挂载点。
4. 查看脚本输出的访问地址。确认页面、接口和实际运行内容后，按[部署后验收](#部署后验收)验证业务。

服务健康且运行内容与待验证代码一致时，直接使用现有环境。日常更新应用会继续使用原来的数据库、Redis、日志和上传卷。已有卷不会重新执行数据库初始化脚本。

### 独立首装演练

需要保留开发卷并验证新安装时，在已获授权的本机使用 `start-local.ps1 -Rehearsal`。叠加的 `compose.rehearsal.yml` 要求 Compose 支持 `!reset` 和 `!override`。项目 `joeable-ecwms-rehearsal` 使用独立网络、四个项目卷和 `joeable-ecwms-website:rehearsal` 镜像，仅向 `127.0.0.1:18082` 发布 Website。执行前核对项目名、端口和卷。已有演练卷会复用，不能据此宣称完成空库首装。不要删除原卷。

`start-local.ps1 -Rehearsal -CheckOnly` 只检查正在运行的演练库。首页健康之后，用有权限的身份登录，确认 `GET /basedata/warehouse/options` 返回成功，空仓时 `items` 为空、`total` 为 0。同步字典并分树导入内置配置。重启后复查原账号、权限、资料及自定义值，重复同步与导入应无新增、无冲突。

### 确认打包内容

在仓库根目录检查生成的 JAR。输出应包含首页、站点图标、应用配置脚本、入口脚本和样式表。

```powershell
$target = 'joeable-website-modules/joeable-ecwms-website/target'
$jar = Get-ChildItem -Path "$target/joeable-ecwms-website-*.jar" -File
jar tf $jar.FullName | Select-String '^BOOT-INF/classes/static/(index\.html|favicon\.ico|_app-config-.*\.js|assets/js/entry-.*\.js|assets/css/.*\.css)$'
```

如果浏览器显示的页面和构建内容不符，先确认本机端口对应的容器，再比较 `Get-FileHash $jar.FullName` 与容器中 `/app/app.jar` 的 SHA-256。在下文的 Compose 目录执行 `docker compose exec -T website sha256sum /app/app.jar`。校验值不一致时，检查是否使用同一份源码和镜像构建上下文。

## 首个管理员

本地 `mysql` 服务首次使用空数据卷时，按以下顺序初始化 `joeable_admin` 库。

1. `01-admin-schema.sql` 执行 [Admin 建表脚本](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/_database/joeable-admin-schema.sql)。
2. `02-admin-init-data.sql` 执行 [Admin 基础数据脚本](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/_database/joeable-admin-init-data.sql)，创建总组织（`001`）、超级管理员角色（`001`）、用户代码为 `joeable` 的账号及全部数据权限身份。
3. `03-ecwms-schema.sql` 执行 [ECWMS 完整建表脚本](../database/index.md#使用建表脚本)，增加 61 张业务表。加上 Admin 的 19 张表，共 80 张。

在本地开发环境中，通过项目维护者取得初始口令。基础数据脚本只保存密码散列。首次登录后修改密码，再按[初始配置](../development/index.md#初始配置)导入内置资源和同步系统字典。

### 数据卷与初始化

| 启动方式 | 对账号的影响 |
| --- | --- |
| 使用已有数据卷重新启动 | 保留数据库中的账号和密码，跳过容器初始化脚本 |
| 手动执行基础数据脚本 | 任一业务表存在记录时跳过整批写入，包括已逻辑删除的记录 |
| 直接运行 JAR | 不执行初始化 SQL，部署方负责预置管理员 |

### 独立部署

Compose 的 MySQL 用户用于连接数据库。正式部署时使用独立口令，跳过开发用基础数据脚本。

1. 分别预置唯一的总组织和超级管理员角色。两者编码均为 `001`，`parent_id` 为 SQL `NULL`。其他组织与角色由应用分配编码。
2. 按[用户写入规则](../../admin/rights/sys-user.md#写入规则)创建账号。用应用的 `PasswordEncoder` 编码口令，将完整散列保存到 `sys_user.sys_user_pwd`。
3. 在 `sys_rights` 中关联用户、组织和角色，设置数据范围。确认四项记录都已启用且未删除，普通角色按操作逐项授权。

## 常用命令

以下命令在 `joeable-website-modules/joeable-ecwms-website/_docker/` 目录执行。查看状态和日志时，使用与启动脚本相同的 Compose 配置。

| 操作 | 命令 |
| --- | --- |
| 查看服务状态 | `docker compose ps` |
| 跟踪应用日志 | `docker compose logs -f website` |
| 查看 Website 的宿主机映射 | `docker compose port website 8080` |
| 已完成[一体化打包](./index.md#一体化打包)且依赖就绪时更新 Website | `docker compose up -d --build --wait website` |

## 部署后验收

### 检查服务和登录

使用 `docker compose ps` 确认三个服务均处于健康状态，核对 Website 的映射端口和首页地址。先检查待验证的页面或接口是否已经包含预期变更，再使用本地测试账号完成操作。按需准备[权限身份](../../admin/rights/sys-rights.md)和[角色授权](../../admin/rights/sys-role-auth.md)。只能使用本机测试数据。

检查首页、登录和页面刷新，确认运行配置与 `/assets/` 请求均返回对应文件。匿名请求业务接口应收到业务码 `4001`。

按[登录接口](../../admin/system/sys-login.md#http-接口)登录，携带 `Authorization: Bearer <accessToken>` 请求 `GET /rights/sys-user/page?page=1&pageSize=10`，确认管理员可正常查询。

标准响应的 HTTP 状态均为 `200`。验收时同时核对业务码和返回数据。

| 验收场景 | 预期结果 |
| --- | --- |
| 匿名访问用户分页 | `4001` |
| 仅有一个有效身份的管理员登录 | `0`，返回 `accessToken` |
| 普通用户访问已授权的接口 | `0` |
| 普通用户访问未授权的接口 | `4003` |
| 用户登录时有多个有效身份 | `0`，返回 `loginTicket` 和候选身份 |
| 登出后用原令牌访问用户分页 | `4001` |

### 验证业务操作和数据

按改动涉及的功能选择真实入口，沿着页面、接口和存储核对结果。下面以管理员停用普通测试账号为例。

1. 让已分配可用身份的测试账号登录，确认能访问工作台。另用有权限的管理员登录，核对目标账号和用户主键。
2. 从「权限管理 → 用户管理」找到该账号，选择「更多 → 停用」并确认。检查 `POST /rights/sys-user/enabled` 的响应，`code = 0` 且 `data = false` 表示停用成功。
3. 刷新列表，按用户主键核对 MySQL 中的启用状态。检查 Redis 中该用户的原会话已撤销，原会话再次请求登录上下文应返回 `4001`。
4. 在[操作日志](../../admin/logging/sys-log.md)中按操作时间、模块「系统用户」和操作「启停用户」定位记录，核对操作人及结果。日志异步写入时，等待写入完成再核对。

涉及并发写入时，按[用户管理](../../admin/rights/sys-user.md#本地验收)检查竞争和最终记录。涉及文件时，按[文件管理](../../admin/basedata/sys-file.md#本地验收)对照数据库、实际存储内容及业务引用。

### 保留验收结果

记录访问入口、测试数据标识、操作时间、预期结果、实际结果和未覆盖项。保留可定位记录的用户主键、文件 ID 或链路 ID，避免记录密码和令牌。

开发和验收共用已有服务与数据卷。验收前不备份，结束后保持服务运行，保留业务操作形成的最终状态、日志和存储文件。仅清理本次使用且无需保留的临时工具和脚本。清库、清空 Redis、删除数据卷或执行破坏性表结构变更前，须另行获得明确授权。

### 定位启动问题

| 现象 | 检查点 |
| --- | --- |
| 启动脚本提示端口被占用 | 先用 `docker compose ps` 核对本项目映射，再检查其他本机服务。需要变更端口时，在该 Website 的 Compose 配置中调整，随后同步前端代理目标 |
| 表结构与代码不一致 | 核对数据库实际结构和建表脚本，确认差异及变更影响。重启已有数据卷不会重建表 |
| 前端打包中断 | 先查看 Maven 日志中最早的 pnpm 或 Turbo 错误，核对 Node.js、pnpm 与锁文件。资源不足时尝试[限制并发](../../framework/frontend/tooling/index.md#限制并发) |
| 首次启动后找不到初始账号 | 查看 MySQL 首次启动日志中两份脚本的执行情况。已有数据卷要使用原账号，保留卷和业务数据 |
| Website 启动失败 | 查看服务状态、应用日志和依赖容器健康状态，核对容器内的连接地址 |
| 登录页正常，登录失败 | 确认所用数据卷是否已有数据，检查账号、身份和 Redis 连接 |
| 有菜单但页面无法加载 | 核对静态资源路径和组件是否包含在构建包中 |
| 页面刷新后丢失授权 | 检查代理是否转发认证请求头，再核对会话和角色授权 |

## 库内作业及综合查询升级

使用经确认的本地隔离库，保留现有数据卷。先备份库存占用、权限资源和授权关联，核对当前数据库、表结构以及原目录。不要向已建库重放全量脚本。

1. 从业务模块 `_database/joeable-ecwms-schema.sql` 选取 `w_locner_move` 到 `w_locner_frozen_item` 的六条建表语句，只补齐缺失表。核对 ECWMS 共 43 张业务表。
2. 已有第五批资源的环境执行 `joeable-ecwms-v6-upgrade.sql`，补充移仓占用关联、唯一索引及关联排他约束。脚本校验原网页目录和库存查询后原位更新目录名称和排序，保留资源及授权主键。MySQL 结构变更独立提交，若目录校验失败需核对已完成的结构变更和原资源，再按实际状态重跑。全新环境按当前结构及新资源初始化。
3. 用 Website 的本地脚本重新构建并等待健康。通过资源管理分别导入网页 `locner.json`、`stock.json` 及手持终端 `pda.json`，在字典管理同步库存变动类型。重复导入应全部跳过。原角色按原授权访问库存查询，新增作业权限按岗位单独授权。
4. 重新登录，检查[库内作业](../development/internal.md)三个页面及[手持端](../mobile/index.md)。核对计划占用、移仓配对流水、差异复盘、冻结释放、盲盘查询保护及入库撤销。

## 出库接入

在已具备 43 张基础资料、作业规则、入库、库存及库内作业表的隔离环境，先核对同名对象。从业务模块 `_database/joeable-ecwms-schema.sql` 提取 `w_locout_order` 至 `w_locout_load_item` 共十条建表语句。已有同名表时先比对[字段字典](../database/outbound.md)，不得重复创建或覆盖。建表后核对 53 张业务表。库存占用查询会关联出库作业，需先备齐结构再运行新版。

1. 使用本节的本地启动脚本构建 Website。启动成功后在超管运维导入网页后台的 `locout.json` 和手持终端的 `pda.json`。核对新增和冲突数，重复导入只跳过相同节点。
2. 同步系统字典，检查 `LOCOUT_ORDER_STATUS` 和 `WAVE_STATUS` 各五项。按岗位配置对应树的查询、执行和确认权限，重新登录。
3. 准备独立货物批次和复核区库位。按[出库回归检查](../development/outbound.md)逐笔核对分配、拣货、复核与装车后的余额、占用及事件。

## 费用管理升级 {#cost}

1. 预检业务库和备份，确认第七批的 53 张业务表可用。已有同名费用表时先比对[字段字典](../database/cost.md)，禁止覆盖建表。新增环境使用完整建表脚本，原有环境只执行 `joeable-logical-ecwms/_database/joeable-ecwms-schema.sql` 的费用段，从 `f_cost_contract` 到 `f_cost_item_rate` 共八张。核对总数 61，不修改前七批业务表。
2. 已有目录使用 `_database/joeable-ecwms-v8-upgrade.sql` 校验 Web 根目录和原排序，将日志管理调至 31。旧版计费依据字典中，脚本仅把 `COST_BASIS.ORDER` 的默认名称「订单数」更新为「单票数（按作业单）」。保留自定义名称、资源主键及原授权。首次安装使用新版内置配置。
3. 更新 Website，在资源管理的网页后台导入 `cost.json`。费用管理位于综合查询与日志管理之间，含五个页面。重复导入已有项应跳过。通过字典同步新增六本、十九项，重新登录检查菜单和授权。
4. 用隔离样本验证费率、合同、试算、未闭账拒绝、关闭账期并发生成、原始单据追溯和对账调整。核算后核实库存余额与库存流水均未被计费过程改写。详见[计费接口和时间口径](../development/cost.md)。
