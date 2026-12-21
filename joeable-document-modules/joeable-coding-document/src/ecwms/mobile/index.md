# Android 手持终端

入口工程为 `joeable-mobile-modules/joeable-ecwms-pda`。应用标识为 `com.joeableframework.ecwms.pda`。Kotlin 与 Jetpack Compose 构建原生界面，Navigation Compose 维护业务页栈，Retrofit 和 OkHttp 连接同一个 Website。在线确认收货与上架。

## 构建和安装

使用配置好 Android SDK 的开发环境。项目最低 API 23，编译和目标 API 36，Java 兼容级别 17。进入手持端工程，在 PowerShell 执行项目包装脚本。

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

测试包输出到 `app/build/outputs/apk/debug/app-debug.apk`，仅供测试。通过获准的独立模拟器或测试设备安装。连接多台设备时明确指定目标序列号。

```powershell
adb devices
adb -s $serial install -r app/build/outputs/apk/debug/app-debug.apk
```

本地调试包连接[隔离 Website](../deployment/docker.md)可在模拟器填写 `http://10.0.2.2:18081/`。实体设备按现场可达地址配置。正式环境使用 HTTPS。更换服务地址后退出原会话并重新认证。

## 会话和导航

1. 使用 `/system/login/sign-in` 登录。出现身份选择时使用选中的身份继续。获取 `/system/login/context` 后基于当前岗位权限加载手持端。使用 Bearer 会话，不在设备保存明文密码。
2. `SYS_RES_PDA_TREE` 管理独立权限。通过 `/pda/locin/warehouses` 获取授权仓库，恢复仍可用的上次选择。Web 资源导入和手持端资源导入分别执行。
3. 工作台、设置、我的保留各自导航状态。进入入库业务隐藏底栏，返回后恢复。个人资料与改密共用 Admin 接口，退出调用 `/system/login/sign-out`。
4. DataStore 保存应用偏好。扫描头以键盘和回车提交，兼容手工输入。反馈和连续扫描由设备端设置控制。未开放模块不发起业务写入。

## 手持作业界面

- `navigation/PdaApp.kt` 使用原生导航栈。工作台、设置和我的共享底栏，作业页在系统安全区内展示底部操作。全局忙碌状态阻止重复点击，保留扫码队列。
- `common/ui` 统一主题、标题、作业模式、数量进度、库位、选择面板、空状态及原请求重试提示。主要按钮最小高度为 52dp。登录和工作台使用本地 WebP 插画、JOE 标识与矢量图标，作业数据均取自当前会话。
- `common/scanner/ScanField.kt` 使用 Compose 状态式文本框。自动聚焦时关闭软键盘，键盘按钮切换至手工输入。普通回车、数字键盘回车和键盘完成键共用入队逻辑。扫码框只负责提交条码，业务确认与原请求重试由对应作业持有。
- `InboundWork.receiptTotals` 按任务主键汇总收货草稿的正残品数量。界面余量扣除已收和当前任务全部草稿，提交仍保留每个托盘、批次及品质明细。盘点的已保存进度按明细数计算，盲盘隐藏账面量。
- 回归时使用独立模拟器，至少核对 480 × 800 竖屏及另一种密度，检查系统栏、手工键盘、连续扫码、身份和仓库切换、盲盘、误退确认、错误重试。模拟键盘扫码不覆盖厂商扫码服务和实体按键。

## 入库调用顺序

以下接口均以 `/pda/locin` 开头，授权码以 `Ecwms:Pda:Locin:` 开头。

| 环节 | 方法和路径 | 关键数据 |
| --- | --- | --- |
| 选择作业 | GET `jobs`、`scan-job` | 仓库、作业号、类型和版本 |
| 收货定位 | GET `scan-pallet`、`scan-sku` | 预报实物托盘号或商品包装条码、任务主键 |
| 库位识别 | GET `scan-bin` | 当前仓库及库位条码 |
| 确认收货 | POST `receive` | 实收品质行、收货库位、版本、执行键 |
| 少收结清 | POST `force-complete` | 作业版本及任务范围 |
| 上架定位 | GET `pending-putaway` | 待上架来源、品质、批次及建议位置 |
| 确认上架 | POST `putaway` | 来源库存、实际位置、数量、实际托盘及执行键 |
| 操作核对 | GET `records` | 按作业和操作类型查询收货或上架记录 |

共享[库存过账契约](../development/inbound.md)。同条码命中多个任务或来源时由操作员选择。切换品质时根据本次扫码尚未登记的差额计算建议数量。连接中断时保留待确认输入，先核对业务记录，重试同一次确认须沿用执行键。服务端拒绝过期版本后刷新详情。

## 联调检查

用独立测试身份选择已授权仓库。Web 创建并审核作业，手持端扫描一箱 100，提交正品 96 和残次 4。分托上架并从 Web 库存明细核对来源一致、位置分开、总量 100、可用 96。再从 Web 收货并在手持端上架。模拟器键盘可检查输入、回车、焦点、导航和网络行为，实体设备另测扫码头输出模式及扫描节奏。

## 库内作业和综合查询

底部三个入口保持不变，进入业务页后隐藏底栏。使用 `SYS_RES_PDA_TREE` 下的操作权限。公共仓库列表 `GET /pda/common/warehouses` 可独立服务查询岗位。已有入库岗位仍能按入库授权读取仓库。切仓后重新按仓库范围核对候选。

| 基础路径 | 入口 | 说明 |
| --- | --- | --- |
| `/pda/common` | warehouses、stock、bin | 仓库切换、现场选库存及实际目标定位 |
| `/pda/move` | page、get-by-id、execute、instant | 计划和即时移仓分别鉴权。计划按实际目标分批执行 |
| `/pda/count` | tasks、detail、claim、options、record | 领取、初盘、复盘与补录。盲盘过滤由服务端执行 |
| `/pda/frozen` | freeze、page、get-by-id | 确认冻结及记录查询。解冻在 Web 办理 |
| `/pda/query` | scan、stock、sku、bin、pallet | 统一扫码及四类分页查询。查量需通过盲盘校验 |

扫码传当前 `warehouseId` 和完整 `keyword`，保留前导零与大小写。扫描仅返回有权限的候选，重码由用户选择。库存查询权限可识别在库商品、实物托盘及库位，不能扩大到无权查看的档案。只展示商品档案时按有效服务关系查询包装和条码。库位余量同时考虑实际库存和上架、移仓计划。

操作键和计量规则见[库内作业与库存占用](../development/internal.md)。在隔离模拟器验证扫码头键盘输入、回车、重码、网络重试、按单部分执行、盘点账面隐藏和冻结记录同步。实体设备需另行核实扫码头配置。

## 出库扫码

按当前授权仓库进入出库作业，进入子页面后隐藏底栏。扫码字段保留大小写和前导零。同一次网络重试复用原请求与执行键，用户改变内容后重新生成。所有写操作在服务端重新校验权限、仓库、明细及库存，参见[出库事务](../development/outbound.md)。

| 入口 | 读取 | 确认 |
| --- | --- | --- |
| 按单或波次拣货 | `GET /pda/pick/scan` 传仓库、单号和波次标识 | `POST /pda/pick/confirm`，异常报 `/pda/pick/exception` |
| 打包复核 | `GET /pda/review/scan` 按作业取待核行 | `POST /pda/review/confirm` |
| 装车出库 | `GET /pda/load/scan`、`GET /pda/load/vehicle` | `POST /pda/load/confirm` |

手持端以 `Ecwms:Pda:Pick`、`Ecwms:Pda:Review`、`Ecwms:Pda:Load` 为前三段权限码，扫描与过账独立授权。安排计划、组波及换来源由 Web 完成。
