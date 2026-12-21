# 库存综合查询

六张只读报表在 Logical ECWMS 的 `modules.stock` 内实现。Web 在 `views/stock` 下保留独立路由，业务筛选、表格和追溯共用 `report` 目录。继续使用原库存查询 `/stock/item` 和已有 61 张业务表。报表不读取合同仓租日依据，不写库存及流水。

## 接口

各路径提供 GET `/page`、`/details`、`/totals`。库龄另有 GET `/stock/aging/distribution`。每次请求传入 `warehouseId`、`page`、`pageSize`。日期按 YYYY-MM-DD 传递。

| 基础路径 | 筛选与业务依据 |
| --- | --- |
| `/stock/inbound` | 收货流水按来源、品质展开，接收单据、供应商、包装和库存条件 |
| `/stock/outbound` | LOAD 关联有效装车单与装车明细，可按波次、车辆、承运商、平台和快递号过滤 |
| `/stock/snapshot` | endDate 默认当地昨天。按来源、库存行、品质、阶段、库位及实物托盘还原 |
| `/stock/balance` | startDate 至 endDate。metric 支持 QUANTITY、PIECE、NET、GROSS、VOLUME。明细按批次，传 adjustment 为 GAIN 或 LOSS 时按盘点事件展开 |
| `/stock/aging` | endDate 默认今天，limits 为五个严格递增的正整数，bucket 为 0 到 5 |
| `/stock/expiry` | 当前实物，warningDays 接受零，expiryStatus 支持 EXPIRED、TODAY、WARNING、NORMAL、UNKNOWN |

返回 items、total、cutoff、timeZone、startDate、endDate、today。首次不传 cutoff，分页、合计和关联查询传回原毫秒值。重新查询使用新截止时间。该值界定已过账事件的时间范围，不冻结商品名称、预警配置等基础资料。查询结果按数量、件数、重量及体积单位分组。计量不全返回空值及 missingMeasure，位置或时间异常通过 inconsistent 提示核查。

## 时间和库存

StockReportFacade 先校验仓库可见性及 LocnerCountGuard.checkRead。按仓库时区计算开始日零点和末日次日零点，左闭右开。收货按 w_stock_origin.receive_time，装车按已确认的 w_locout_load.load_time，盘点和内部转移按 w_stock_event.event_time。装车时间已经是仓库时间，其余时间由系统时区换算。MySQL 要能解析应用及仓库的命名时区。

当前库龄、效期优先用 w_stock_item。首次截止之后有新过账时沿用原截止重放。历史查询在 StockEventItemMapper 内按 w_stock_event_item 的增减汇总，完整反向事件与原事件按截止时间成对排除。收发存仅取收货、装车、盘盈和盘亏。历史位置同时包含上架、移仓和拣货等实际转移。汇总和分页在数据库完成。

复核时检查收发存的期初、期末分别等于开始日前一天、末日的静态库存。按相同授权和过滤条件核对收货、装车、库龄各段以及实际库存。覆盖归零、跨月补录、跨时区午夜、冲销、零天预警、未知效期和缺失计量。大仓重点检查按仓库和时间过滤、反向事件关联和分组分页的执行计划。

## 接入

按[资源导入](./resources.md)补充 stock.json。保留 StockItem 及原授权。新增四段式权限前缀为 Ecwms:Stock 下的 Inbound、Outbound、Snapshot、Balance、Aging、Expiry。分别配置 Page、Details、Totals，库龄图表增加 Distribution。授权仓库选项及岗位所需的其他资料选项。仅有查询权限时不展示未授权单据入口。
